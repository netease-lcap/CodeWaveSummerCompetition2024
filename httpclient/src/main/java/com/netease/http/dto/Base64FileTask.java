package com.netease.http.dto;

import com.netease.lowcode.core.annotation.NaslStructure;
import com.netease.lowcode.core.annotation.Required;

/**
 * base64 文件上传任务。
 */
@NaslStructure
public class Base64FileTask {
    /**
     * 业务唯一标识，可用于回填结果。
     */
    public String id;

    /**
     * 原文件名，用于生成目标对象名。
     */
    @Required
    public String fileName;

    /**
     * 文件内容，支持纯 base64 或 data:...;base64,... 格式。
     */
    @Required
    public String base64Content;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getBase64Content() {
        return base64Content;
    }

    public void setBase64Content(String base64Content) {
        this.base64Content = base64Content;
    }
}
