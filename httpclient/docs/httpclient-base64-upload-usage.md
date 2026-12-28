# httpclient base64 文件上传使用说明

依赖库版本：`httpclient 1.6.1`

## 1. 功能说明

新增两个服务端逻辑，用于将 base64 文件内容上传到目标 OSS，并返回访问地址：

```text
uploadBase64ToS3(base64Content, fileName)
uploadBase64ToS3Batch(tasks, concurrency)
```

- 不读写业务数据库；
- 不需要源 S3 的 `fileUrl` 和 `header`；
- 目标 OSS 配置沿用现有的 `targetS3*` 配置；
- 支持纯 base64 和 `data:...;base64,...` 格式。

## 2. 前置条件

导入依赖库包 `library-httpclient-1.6.1.zip`，并确认目标 OSS 配置已填写：

```text
targetS3Endpoint
targetS3Bucket
targetS3AccessKey
targetS3SecretKey
targetS3SinkPath
```

可选配置：

```text
targetS3Region              默认 us-east-1
targetS3AppId               默认 /（表示不拼接应用目录）
targetS3UrlPrefix           默认 /upload
targetS3PathStyleAccessEnabled  默认 false
```

## 3. 单文件上传

调用：

```text
uploadBase64ToS3(base64Content, fileName)
```

入参：

- `base64Content`：文件内容；
- `fileName`：原文件名。

返回：目标访问地址。失败时抛出 `TransferCommonException`。

示例：

```text
url = uploadBase64ToS3(base64Content, "资讯中心发文模版整理.docx")
```

## 4. 批量上传

### 4.1 准备任务

使用 `Base64FileTask`：

| 字段 | 说明 |
| --- | --- |
| `id` | 业务唯一标识，建议填写，便于结果回填 |
| `fileName` | 原文件名 |
| `base64Content` | 文件内容 |

示例：

```json
[
  {
    "id": "attachment-001",
    "fileName": "资讯中心发文模版整理.docx",
    "base64Content": "JVBERi0xLjQK..."
  },
  {
    "id": "attachment-002",
    "fileName": "通知.pdf",
    "base64Content": "data:application/pdf;base64,JVBERi0xLjQK..."
  }
]
```

### 4.2 调用

```text
results = uploadBase64ToS3Batch(tasks, 3)
```

`concurrency` 可空，默认 3。

### 4.3 返回结果

返回 `List<BatchFileResult>`：

| 字段 | 说明 |
| --- | --- |
| `id` | 对应任务 id |
| `success` | 是否成功 |
| `url` | 成功时的目标地址 |
| `error` | 失败原因 |

业务侧按 `id` 将 `url` 写回业务表；失败项记录 `error` 后可重新提交。

## 5. 命名和注意事项

- 每个任务生成独立目标对象名，格式为：

```text
原文件名_<17位时间戳>.<扩展名>
```

- base64 上传不做去重，同一个文件名、同一个内容上传多次也会生成不同 URL；
- 单文件失败会抛出异常；批量中是单条失败，不影响其他任务；
- 批量接口不自动重试；
- base64 内容会先解码为临时文件再上传，成功后删除临时文件；
- base64 会增大请求内容体积，大文件建议优先使用 URL 下载迁移方式。
