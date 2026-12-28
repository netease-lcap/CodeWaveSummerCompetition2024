package com.netease.http.dto;

import com.netease.lowcode.core.annotation.NaslStructure;
import com.netease.lowcode.core.annotation.Required;

import java.util.Map;

/**
 * 批量迁移任务项。
 */
@NaslStructure
public class BatchFileTask {
    /**
     * 业务唯一标识，可用于回填结果；为空时使用 fileUrl。
     */
    public String id;

    /**
     * 源文件地址。
     */
    @Required
    public String fileUrl;

    /**
     * 原文件名，用于提取后缀和选择目标文件名。
     */
    public String fileName;

    /**
     * 源 S3 请求头，包含 Authorization、x-amz-date 等。
     */
    @Required
    public Map<String, String> header;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Map<String, String> getHeader() {
        return header;
    }

    public void setHeader(Map<String, String> header) {
        this.header = header;
    }
}
