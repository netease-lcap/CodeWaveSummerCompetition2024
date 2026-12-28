package com.netease.http.config;

import com.netease.lowcode.core.EnvironmentType;
import com.netease.lowcode.core.annotation.Environment;
import com.netease.lowcode.core.annotation.NaslConfiguration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * 目标 S3 兼容存储配置。
 *
 * 配置值由应用/环境提供，不在依赖库中写死。
 */
@Configuration
public class S3UploadProperties {

    @Value("${targetS3Endpoint:}")
    @NaslConfiguration(defaultValue = {
            @Environment(type = EnvironmentType.DEV, value = ""),
            @Environment(type = EnvironmentType.ONLINE, value = "")
    })
    private String targetS3Endpoint;

    @Value("${targetS3Bucket:}")
    @NaslConfiguration(defaultValue = {
            @Environment(type = EnvironmentType.DEV, value = ""),
            @Environment(type = EnvironmentType.ONLINE, value = "")
    })
    private String targetS3Bucket;

    @Value("${targetS3Region:us-east-1}")
    @NaslConfiguration(defaultValue = {
            @Environment(type = EnvironmentType.DEV, value = "us-east-1"),
            @Environment(type = EnvironmentType.ONLINE, value = "us-east-1")
    })
    private String targetS3Region;

    @Value("${targetS3AccessKey:}")
    @NaslConfiguration(defaultValue = {
            @Environment(type = EnvironmentType.DEV, value = ""),
            @Environment(type = EnvironmentType.ONLINE, value = "")
    })
    private String targetS3AccessKey;

    @Value("${targetS3SecretKey:}")
    @NaslConfiguration(defaultValue = {
            @Environment(type = EnvironmentType.DEV, value = ""),
            @Environment(type = EnvironmentType.ONLINE, value = "")
    })
    private String targetS3SecretKey;

    /**
     * OSS 根目录，例如 zszqzxz。
     */
    @Value("${targetS3SinkPath:}")
    @NaslConfiguration(defaultValue = {
            @Environment(type = EnvironmentType.DEV, value = ""),
            @Environment(type = EnvironmentType.ONLINE, value = "")
    })
    private String targetS3SinkPath;

    /**
     * 目标应用目录；为空或 / 时不拼接。
     */
    @Value("${targetS3AppId:/}")
    @NaslConfiguration(defaultValue = {
            @Environment(type = EnvironmentType.DEV, value = "/"),
            @Environment(type = EnvironmentType.ONLINE, value = "/")
    })
    private String targetS3AppId;

    /**
     * 访问地址前缀，例如 /upload 或完整域名加 /upload。
     */
    @Value("${targetS3UrlPrefix:/upload}")
    @NaslConfiguration(defaultValue = {
            @Environment(type = EnvironmentType.DEV, value = "/upload"),
            @Environment(type = EnvironmentType.ONLINE, value = "/upload")
    })
    private String targetS3UrlPrefix;

    @Value("${targetS3PathStyleAccessEnabled:false}")
    @NaslConfiguration(defaultValue = {
            @Environment(type = EnvironmentType.DEV, value = "false"),
            @Environment(type = EnvironmentType.ONLINE, value = "false")
    })
    private Boolean targetS3PathStyleAccessEnabled;

    public String getTargetS3Endpoint() {
        return targetS3Endpoint;
    }

    public void setTargetS3Endpoint(String targetS3Endpoint) {
        this.targetS3Endpoint = targetS3Endpoint;
    }

    public String getTargetS3Bucket() {
        return targetS3Bucket;
    }

    public void setTargetS3Bucket(String targetS3Bucket) {
        this.targetS3Bucket = targetS3Bucket;
    }

    public String getTargetS3Region() {
        return targetS3Region;
    }

    public void setTargetS3Region(String targetS3Region) {
        this.targetS3Region = targetS3Region;
    }

    public String getTargetS3AccessKey() {
        return targetS3AccessKey;
    }

    public void setTargetS3AccessKey(String targetS3AccessKey) {
        this.targetS3AccessKey = targetS3AccessKey;
    }

    public String getTargetS3SecretKey() {
        return targetS3SecretKey;
    }

    public void setTargetS3SecretKey(String targetS3SecretKey) {
        this.targetS3SecretKey = targetS3SecretKey;
    }

    public String getTargetS3SinkPath() {
        return targetS3SinkPath;
    }

    public void setTargetS3SinkPath(String targetS3SinkPath) {
        this.targetS3SinkPath = targetS3SinkPath;
    }

    public String getTargetS3AppId() {
        return targetS3AppId;
    }

    public void setTargetS3AppId(String targetS3AppId) {
        this.targetS3AppId = targetS3AppId;
    }

    public String getTargetS3UrlPrefix() {
        return targetS3UrlPrefix;
    }

    public void setTargetS3UrlPrefix(String targetS3UrlPrefix) {
        this.targetS3UrlPrefix = targetS3UrlPrefix;
    }

    public Boolean getTargetS3PathStyleAccessEnabled() {
        return targetS3PathStyleAccessEnabled;
    }

    public void setTargetS3PathStyleAccessEnabled(Boolean targetS3PathStyleAccessEnabled) {
        this.targetS3PathStyleAccessEnabled = targetS3PathStyleAccessEnabled;
    }
}
