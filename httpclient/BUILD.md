# httpclient 本地开发与构建说明

版本：`1.6.1`

## 1. 构建环境

需要：

- JDK 8；
- Maven 3.x；
- 可访问网易内部 Maven 仓库的 `settings.xml`。

注意：本项目必须使用 JDK 8。`lcap-annotation` 依赖 JDK 8 的 `tools.jar`，使用 JDK 17 构建会报找不到 `com.sun:tools:jar:1.7`。

`settings.xml` 中包含私服凭据，不建议提交到源码仓库，也不随源码包分发，请使用各自环境的配置。

## 2. 构建命令

在项目根目录执行：

```bash
mvn -s <settings.xml> -DskipTests package
```

如果本机已有 JDK 8，可直接执行：

```bash
JAVA_HOME=<JDK8路径> mvn -s <settings.xml> -DskipTests package
```

构建成功后生成：

```text
target/httpclient-1.6.1.jar
target/library-httpclient-1.6.1.zip
target/classes/META-INF/nasl-metadata.json
```

`library-httpclient-1.6.1.zip` 是给 CW 资产中心导入的依赖库包。

## 3. 源码结构

```text
src/main/java/com/netease/http/
├── httpclient/
│   ├── HttpClientService.java        原有 HTTP 调用、下载逻辑；新增 downloadFileStream 流式下载
│   ├── S3UploadService.java          目标 OSS 的 S3 SDK 直传
│   ├── LCAPS3BatchClient.java        URL 批量迁移与 base64 上传逻辑
│   └── ...
├── config/
│   └── S3UploadProperties.java       targetS3* 配置项
├── dto/
│   ├── BatchFileTask.java            URL 批量迁移任务
│   ├── BatchFileResult.java          批量结果
│   └── Base64FileTask.java           base64 上传任务
└── util/
    └── S3ObjectNameUtil.java         唯一目标名生成
```

说明文档：

- [README.md](README.md)：依赖库接口说明；
- [docs/httpclient-s3-batch-usage.md](docs/httpclient-s3-batch-usage.md)：URL 批量迁移使用说明；
- [docs/httpclient-base64-upload-usage.md](docs/httpclient-base64-upload-usage.md)：base64 上传使用说明。

## 4. 本次版本的关键行为

- `downloadFileUploadS3Batch` 每个任务生成独立目标对象名，不再按 `fileUrl` 去重；
- 目标对象名为 `原文件名_<17位时间戳>.<扩展名>`；
- 新增 `uploadBase64ToS3`、`uploadBase64ToS3Batch`，base64 上传与 URL 批量迁移分开；
- 目标 OSS 配置使用 `targetS3*`，由运行环境配置，不在代码中写死；
- 旧接口保持不变。

## 5. 运行配置

必填：

```text
targetS3Endpoint
targetS3Bucket
targetS3AccessKey
targetS3SecretKey
targetS3SinkPath
```

可选（均有非空默认值）：

```text
targetS3Region = us-east-1
targetS3AppId = /
targetS3UrlPrefix = /upload
targetS3PathStyleAccessEnabled = false
```

平台文件存储连接器配置与本依赖库的 `targetS3*` 配置目前是两套配置；本依赖库不读取平台文件存储连接器配置。

## 6. 测试

本地测试源码在 `src/test`。本次迁移改造使用过外部 mock 源 S3、mock 目标 S3 进行验证，本地 mock 测试脚本未包含在源码包中。

交付前至少应验证：

1. URL 批量迁移：同一 `fileUrl` 多条任务生成不同目标名和不同 URL；
2. base64 单文件、data URI、批量上传；
3. 大文件流式下载；
4. 旧接口回归；
5. 客户真实目标 OSS 配置；
6. JDK 8 下重新执行 Maven 打包。
