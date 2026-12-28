package com.netease.http.httpclient;

import com.netease.http.dto.Base64FileTask;
import com.netease.http.dto.BatchFileResult;
import com.netease.http.dto.BatchFileTask;
import com.netease.http.dto.RequestParamAllBodyTypeInner;
import com.netease.http.exception.TransferCommonException;
import com.netease.http.util.S3ObjectNameUtil;
import com.netease.lowcode.core.annotation.NaslLogic;
import com.netease.lowcode.core.annotation.Required;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * S3 批量迁移和 base64 文件上传入口。
 *
 * 只负责文件转存并返回 URL，不读写业务表。
 */
@Component
public class LCAPS3BatchClient {
    private static final Logger logger = LoggerFactory.getLogger("LCAP_EXTENSION_LOGGER");
    private static final int DEFAULT_CONCURRENCY = 3;

    @Autowired
    private HttpClientService httpClientService;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private S3UploadService s3UploadService;

    /**
     * 批量下载旧 S3 文件并上传目标 OSS。
     *
     * 每条任务都会生成独立的目标对象名，不再按 fileUrl 去重。
     *
     * @param tasks 待处理任务
     * @param concurrency 并发数，空或小于 1 时默认 3
     * @return 与输入任务一一对应的结果
     */
    @NaslLogic
    public List<BatchFileResult> downloadFileUploadS3Batch(@Required List<BatchFileTask> tasks, Long concurrency) throws TransferCommonException {
        if (tasks == null || tasks.isEmpty()) {
            return new ArrayList<>();
        }
        ensureConfigured();

        int poolSize = resolvePoolSize(concurrency);
        List<BatchFileResult> results = new ArrayList<>(Collections.nCopies(tasks.size(), null));
        List<Integer> positions = new ArrayList<>();
        List<BatchFileTask> validTasks = new ArrayList<>();
        List<String> objectNames = new ArrayList<>();
        Set<String> usedNames = new HashSet<>();

        for (int i = 0; i < tasks.size(); i++) {
            BatchFileTask task = tasks.get(i);
            if (task == null) {
                results.set(i, failure(null, "任务为空"));
                continue;
            }
            String id = StringUtils.hasText(task.getId()) ? task.getId() : task.getFileUrl();
            if (!StringUtils.hasText(task.getFileUrl())) {
                results.set(i, failure(id, "fileUrl不能为空"));
                continue;
            }
            String objectName = S3ObjectNameUtil.generate(
                    task.getFileName(), task.getId(),
                    S3ObjectNameUtil.lastPathSegment(task.getFileUrl()), i, usedNames);
            positions.add(i);
            validTasks.add(task);
            objectNames.add(objectName);
        }

        ExecutorService executor = Executors.newFixedThreadPool(poolSize);
        try {
            List<Future<BatchFileResult>> futures = new ArrayList<>();
            for (int i = 0; i < validTasks.size(); i++) {
                final BatchFileTask task = validTasks.get(i);
                final String objectName = objectNames.get(i);
                futures.add(executor.submit(() -> processTask(task, objectName)));
            }
            for (int i = 0; i < futures.size(); i++) {
                BatchFileResult result;
                try {
                    result = futures.get(i).get();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    result = failure(taskId(validTasks.get(i)), "批量任务执行异常: " + errorMessage(cause));
                }
                results.set(positions.get(i), result);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TransferCommonException("批量任务被中断", e);
        } finally {
            executor.shutdownNow();
        }
        return results;
    }

    /**
     * 将 base64 文件上传到目标 OSS，返回访问地址。
     *
     * 单文件入口，内部复用批量 base64 上传逻辑。
     *
     * @param base64Content 文件内容，支持纯 base64 或 data:...;base64,... 格式
     * @param fileName 原文件名，用于生成目标对象名
     * @return 目标访问地址
     */
    @NaslLogic
    public String uploadBase64ToS3(@Required String base64Content, @Required String fileName) throws TransferCommonException {
        if (!StringUtils.hasText(base64Content)) {
            throw new TransferCommonException(-1, "base64Content不能为空");
        }
        if (!StringUtils.hasText(fileName)) {
            throw new TransferCommonException(-1, "fileName不能为空");
        }
        Base64FileTask task = new Base64FileTask();
        task.setFileName(fileName);
        task.setBase64Content(base64Content);
        List<BatchFileResult> results = uploadBase64ToS3Batch(Collections.singletonList(task), 1L);
        BatchFileResult result = results == null || results.isEmpty() ? null : results.get(0);
        if (result == null) {
            throw new TransferCommonException(-1, "base64文件上传失败");
        }
        if (!Boolean.TRUE.equals(result.getSuccess())) {
            throw new TransferCommonException(-1, result.getError());
        }
        return result.getUrl();
    }

    /**
     * 批量将 base64 文件上传到目标 OSS。
     *
     * @param tasks base64 文件任务列表
     * @param concurrency 并发数，空或小于 1 时默认 3
     * @return 与输入任务一一对应的结果
     */
    @NaslLogic
    public List<BatchFileResult> uploadBase64ToS3Batch(@Required List<Base64FileTask> tasks, Long concurrency) throws TransferCommonException {
        if (tasks == null || tasks.isEmpty()) {
            return new ArrayList<>();
        }
        ensureConfigured();

        int poolSize = resolvePoolSize(concurrency);
        List<BatchFileResult> results = new ArrayList<>(Collections.nCopies(tasks.size(), null));
        List<Integer> positions = new ArrayList<>();
        List<Base64FileTask> validTasks = new ArrayList<>();
        List<String> objectNames = new ArrayList<>();
        Set<String> usedNames = new HashSet<>();

        for (int i = 0; i < tasks.size(); i++) {
            Base64FileTask task = tasks.get(i);
            if (task == null) {
                results.set(i, failure(null, "任务为空"));
                continue;
            }
            String id = base64TaskId(task);
            if (!StringUtils.hasText(task.getBase64Content())) {
                results.set(i, failure(id, "base64Content不能为空"));
                continue;
            }
            if (!StringUtils.hasText(task.getFileName())) {
                results.set(i, failure(id, "fileName不能为空"));
                continue;
            }
            String objectName = S3ObjectNameUtil.generate(
                    task.getFileName(), task.getId(), task.getFileName(), i, usedNames);
            positions.add(i);
            validTasks.add(task);
            objectNames.add(objectName);
        }

        ExecutorService executor = Executors.newFixedThreadPool(poolSize);
        try {
            List<Future<BatchFileResult>> futures = new ArrayList<>();
            for (int i = 0; i < validTasks.size(); i++) {
                final Base64FileTask task = validTasks.get(i);
                final String objectName = objectNames.get(i);
                futures.add(executor.submit(() -> processBase64Task(task, objectName)));
            }
            for (int i = 0; i < futures.size(); i++) {
                BatchFileResult result;
                try {
                    result = futures.get(i).get();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    result = failure(base64TaskId(validTasks.get(i)), "批量任务执行异常: " + errorMessage(cause));
                }
                results.set(positions.get(i), result);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TransferCommonException("批量任务被中断", e);
        } finally {
            executor.shutdownNow();
        }
        return results;
    }

    private BatchFileResult processTask(BatchFileTask task, String objectName) {
        File tempFile = null;
        BatchFileResult result = new BatchFileResult();
        result.setId(taskId(task));
        try {
            RequestParamAllBodyTypeInner requestParam = new RequestParamAllBodyTypeInner();
            requestParam.setUrl(task.getFileUrl());
            requestParam.setHttpMethod(HttpMethod.GET.name());
            requestParam.setHeader(task.getHeader() == null ? new HashMap<>() : task.getHeader());
            tempFile = httpClientService.downloadFileStream(requestParam, restTemplate, task.getFileName());
            if (tempFile == null) {
                throw new TransferCommonException(-1, "源文件下载失败");
            }
            String url = s3UploadService.uploadFile(tempFile, objectName);
            result.setSuccess(true);
            result.setUrl(url);
            result.setError("");
        } catch (Exception e) {
            result.setSuccess(false);
            result.setUrl("");
            result.setError(errorMessage(e));
            logger.error("S3批量迁移单文件失败, id={}, fileUrl={}", result.getId(), task.getFileUrl(), e);
        } finally {
            if (tempFile != null && tempFile.exists()) {
                tempFile.delete();
            }
        }
        return result;
    }

    private BatchFileResult processBase64Task(Base64FileTask task, String objectName) {
        File tempFile = null;
        BatchFileResult result = new BatchFileResult();
        result.setId(base64TaskId(task));
        try {
            tempFile = decodeBase64ToTempFile(task.getBase64Content());
            String url = s3UploadService.uploadFile(tempFile, objectName);
            result.setSuccess(true);
            result.setUrl(url);
            result.setError("");
        } catch (Exception e) {
            result.setSuccess(false);
            result.setUrl("");
            result.setError(errorMessage(e));
            logger.error("base64文件上传目标S3失败, id={}", result.getId(), e);
        } finally {
            if (tempFile != null && tempFile.exists()) {
                tempFile.delete();
            }
        }
        return result;
    }

    private File decodeBase64ToTempFile(String base64Content) throws IOException {
        String content = base64Content.trim();
        if (content.regionMatches(true, 0, "data:", 0, 5)) {
            int commaIndex = content.indexOf(',');
            if (commaIndex < 0) {
                throw new IOException("data URI格式错误");
            }
            content = content.substring(commaIndex + 1);
        }
        File tempFile = File.createTempFile("httpclient-base64-", ".tmp");
        try (InputStream inputStream = Base64.getMimeDecoder().wrap(
                new ByteArrayInputStream(content.getBytes(StandardCharsets.US_ASCII)));
             OutputStream outputStream = new FileOutputStream(tempFile)) {
            byte[] buffer = new byte[64 * 1024];
            int len;
            while ((len = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, len);
            }
        } catch (Exception e) {
            if (tempFile.exists()) {
                tempFile.delete();
            }
            throw new IOException("base64解码失败: " + errorMessage(e), e);
        }
        return tempFile;
    }

    private void ensureConfigured() throws TransferCommonException {
        if (!s3UploadService.isConfigured()) {
            throw new TransferCommonException(-1, "目标 S3 未配置完整，请先配置 targetS3Endpoint/targetS3Bucket/targetS3AccessKey/targetS3SecretKey/targetS3SinkPath");
        }
    }

    private static int resolvePoolSize(Long concurrency) {
        if (concurrency == null || concurrency <= 0) {
            return DEFAULT_CONCURRENCY;
        }
        return concurrency > Integer.MAX_VALUE ? Integer.MAX_VALUE : concurrency.intValue();
    }

    private static String taskId(BatchFileTask task) {
        return StringUtils.hasText(task.getId()) ? task.getId() : task.getFileUrl();
    }

    private static String base64TaskId(Base64FileTask task) {
        if (StringUtils.hasText(task.getId())) {
            return task.getId();
        }
        if (StringUtils.hasText(task.getFileName())) {
            return task.getFileName();
        }
        return "base64";
    }

    private static String errorMessage(Throwable throwable) {
        if (throwable == null) {
            return "未知错误";
        }
        String message = throwable.getMessage();
        return StringUtils.hasText(message) ? message : throwable.getClass().getName();
    }

    private static BatchFileResult failure(String id, String error) {
        BatchFileResult result = new BatchFileResult();
        result.setId(id);
        result.setSuccess(false);
        result.setUrl("");
        result.setError(error);
        return result;
    }
}
