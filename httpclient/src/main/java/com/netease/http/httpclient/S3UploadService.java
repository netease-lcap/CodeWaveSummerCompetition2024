package com.netease.http.httpclient;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.PutObjectRequest;
import com.netease.http.config.S3UploadProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.File;

/**
 * 直传客户自己的 S3 兼容 OSS。
 *
 * 不依赖平台文件存储连接器，因此不会受到后端访问不到应用侧连接器配置的影响。
 */
@Component
public class S3UploadService {
    private static final Logger logger = LoggerFactory.getLogger("LCAP_EXTENSION_LOGGER");
    private static final String DEFAULT_REGION = "us-east-1";

    private final S3UploadProperties properties;
    private volatile AmazonS3 s3Client;

    public S3UploadService(S3UploadProperties properties) {
        this.properties = properties;
    }

    public boolean isConfigured() {
        return StringUtils.hasText(properties.getTargetS3Endpoint())
                && StringUtils.hasText(properties.getTargetS3Bucket())
                && StringUtils.hasText(properties.getTargetS3AccessKey())
                && StringUtils.hasText(properties.getTargetS3SecretKey())
                && StringUtils.hasText(properties.getTargetS3SinkPath());
    }

    public String uploadFile(File file, String objectName) {
        if (file == null) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        if (!StringUtils.hasText(objectName)) {
            throw new IllegalArgumentException("目标对象名不能为空");
        }
        String objectKey = buildObjectKey(objectName);
        try {
            PutObjectRequest request = new PutObjectRequest(properties.getTargetS3Bucket(), objectKey, file);
            getClient().putObject(request);
            return buildUrl(objectKey);
        } catch (Exception e) {
            logger.error("上传目标 S3 失败, objectKey={}", objectKey, e);
            throw new IllegalStateException("上传目标 S3 失败: " + e.getMessage(), e);
        }
    }

    /**
     * 目标 key = sinkPath/appId/objectName，空目录自动跳过。
     */
    public String buildObjectKey(String objectName) {
        String sinkPath = trimSlashes(properties.getTargetS3SinkPath());
        String appId = trimSlashes(properties.getTargetS3AppId());
        String name = trimSlashes(objectName);
        StringBuilder key = new StringBuilder();
        if (StringUtils.hasText(sinkPath)) {
            key.append(sinkPath).append('/');
        }
        if (StringUtils.hasText(appId)) {
            key.append(appId).append('/');
        }
        key.append(name);
        return key.toString();
    }

    public String buildUrl(String objectKey) {
        String prefix = properties.getTargetS3UrlPrefix();
        if (!StringUtils.hasText(prefix)) {
            prefix = "/upload";
        }
        prefix = trimTrailingSlash(prefix.trim());
        return prefix + "/" + trimSlashes(objectKey);
    }

    private AmazonS3 getClient() {
        AmazonS3 client = this.s3Client;
        if (client == null) {
            synchronized (this) {
                client = this.s3Client;
                if (client == null) {
                    client = createClient();
                    this.s3Client = client;
                }
            }
        }
        return client;
    }

    private AmazonS3 createClient() {
        if (!isConfigured()) {
            throw new IllegalStateException("目标 S3 未配置完整：targetS3Endpoint/targetS3Bucket/targetS3AccessKey/targetS3SecretKey/targetS3SinkPath 均为必填");
        }
        String region = properties.getTargetS3Region();
        if (!StringUtils.hasText(region)) {
            region = DEFAULT_REGION;
        }
        AmazonS3ClientBuilder builder = AmazonS3ClientBuilder.standard()
                .withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(
                        properties.getTargetS3Endpoint().trim(), region.trim()))
                .withCredentials(new AWSStaticCredentialsProvider(new BasicAWSCredentials(
                        properties.getTargetS3AccessKey().trim(),
                        properties.getTargetS3SecretKey().trim())))
                .withPathStyleAccessEnabled(Boolean.TRUE.equals(properties.getTargetS3PathStyleAccessEnabled()))
                // 部分 S3 兼容存储对 aws-chunked 支持不完整，使用标准 Content-Length PUT。
                .withChunkedEncodingDisabled(true);
        return builder.build();
    }

    private static String trimSlashes(String value) {
        if (value == null) {
            return "";
        }
        String result = value.trim();
        while (result.startsWith("/")) {
            result = result.substring(1);
        }
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static String trimTrailingSlash(String value) {
        String result = value;
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
