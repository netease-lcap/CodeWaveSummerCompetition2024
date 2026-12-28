package com.netease.http.dto;

import com.netease.lowcode.core.annotation.NaslStructure;

/**
 * 批量迁移结果项。
 */
@NaslStructure
public class BatchFileResult {
    public String id;
    public Boolean success;
    public String url;
    public String error;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
