# httpclient S3 批量迁移使用说明
 
依赖库版本：`httpclient 1.6.1`

## 1. 功能说明

本版本新增服务端依赖库逻辑：

```text
LCAPS3BatchClient.downloadFileUploadS3Batch(tasks, concurrency)
LCAPS3BatchClient.uploadBase64ToS3(base64Content, fileName)
LCAPS3BatchClient.uploadBase64ToS3Batch(tasks, concurrency)
```

用于批量读取源 S3 文件或 base64 文件并上传到目标 OSS（S3 兼容协议），返回每个文件的访问地址或失败原因。该逻辑不读取、不写入业务数据库。

主要特性：

- 流式下载，大文件不整文件进入内存；
- 每个任务生成独立目标对象名，避免同名覆盖；
- 按批并发处理；
- 支持 base64 文件直接上传；
- 单条失败不影响整批；
- 目标 OSS 使用 S3 兼容协议直传；
- 原有 `httpclient` 单文件接口和平台上传逻辑保持不变。

## 2. 导入依赖库

1. 将依赖库包 `library-httpclient-1.6.1.zip` 上传至 CW 资产中心；
2. 在应用依赖库管理中导入 `httpclient` 1.6.1；
3. 在 CW 服务端逻辑中调用新增依赖库逻辑。

## 3. 目标 OSS 配置

目标 OSS 的以下参数由部署环境配置，测试环境和生产环境分别维护。

| 配置项 | 说明 | 是否必填 |
| --- | --- | --- |
| `targetS3Endpoint` | 目标 OSS 的 S3 endpoint | 是 |
| `targetS3Bucket` | 目标 bucket | 是 |
| `targetS3Region` | 目标 region；默认 `us-east-1`，可按实际修改 | 否 |
| `targetS3AccessKey` | 目标 OSS AccessKey | 是 |
| `targetS3SecretKey` | 目标 OSS SecretKey | 是 |
| `targetS3SinkPath` | 目标根目录，按客户实际配置填写 | 是 |
| `targetS3AppId` | 应用目录；默认 `/`，表示不拼接应用目录 | 否 |
| `targetS3UrlPrefix` | 返回地址前缀，默认 `/upload`；也可配置完整域名前缀 | 否 |
| `targetS3PathStyleAccessEnabled` | 是否使用 path-style，默认 `false` | 否 |

目标对象的 key 拼接规则：

```text
targetS3SinkPath / targetS3AppId / 对象名
```

返回地址拼接规则：

```text
targetS3UrlPrefix / targetS3SinkPath / targetS3AppId / 对象名
```

例如：

```text
targetS3SinkPath = <目标根目录>
targetS3AppId = <应用ID>
targetS3UrlPrefix = /upload
```

对象名为 `a.pdf` 时：

```text
目标 key：<目标根目录>/<应用ID>/a.pdf
返回地址：/upload/<目标根目录>/<应用ID>/a.pdf
```

AK/SK 等敏感配置请在 CW 配置中维护，不要写入页面逻辑、代码仓库或交付文档。

## 4. 批量任务结构

每个任务使用 `BatchFileTask`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | String | 业务唯一标识，建议使用 `FileStoreName` 或附件唯一 ID；为空时结果中回退使用 `fileUrl` |
| `fileUrl` | String | 源 S3 文件完整地址，必填 |
| `fileName` | String | 原文件名，用于识别后缀及生成目标对象名；可空 |
| `header` | Map<String, String> | 源 S3 请求头，包含 `Authorization`、`x-amz-date` 等鉴权信息，必填 |

`fileUrl` 示例：

```text
http://<源S3 host>/<bucket>/<FileStoreName>
```

`header` 沿用现有的 SigV2 签名逻辑生成。

## 5. 调用方式

在 CW 服务端逻辑中调用：

```text
downloadFileUploadS3Batch(tasks, concurrency)
```

参数说明：

- `tasks`：任务列表；
- `concurrency`：并发数，可空，默认 3。建议根据目标 OSS 承受能力和临时磁盘空间设置为 3～10。

### 5.1 准备任务

基于旧 `Attachment` 数据逐条准备：

```text
id       = FileStoreName（或附件唯一 ID）
fileUrl  = 源S3 host + "/" + bucket + "/" + FileStoreName
fileName = Attachment.FileName
header   = 现有 SigV2 逻辑生成的 Authorization、x-amz-date 等请求头
```

同一个 `FileStoreName` 被多条附件记录共用时，可以：

- 只生成一个任务，将返回的同一 URL 回填给多条记录；
- 或按记录生成多个任务，每个任务都会上传一份，并生成各自独立的目标地址。

当前接口不再按 `fileUrl` 去重。如需多条记录共用一个 URL，由业务侧只生成一个任务；如需每条记录独立 URL，则每条记录生成一个任务。

### 5.2 分批调用

- 建议每批传入几十到几百条任务，避免一次调用放入大批量数据；
- 拿到当前批次结果后再调用下一批；
- 临时文件空间约等于“并发数 × 单文件大小”，需提前预留磁盘空间。

## 6. 返回结果

每个输入任务返回一个 `BatchFileResult`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | String | 对应任务的 id；id 为空时为 fileUrl |
| `success` | Boolean | 是否成功 |
| `url` | String | 成功时的目标访问地址 |
| `error` | String | 失败原因 |

示例：

```json
[
  {
    "id": "d4e9cb4e-...InfoPubCenter",
    "success": true,
    "url": "/upload/<目标根目录>/<应用ID>/xxx_20261217183032466.pdf",
    "error": ""
  },
  {
    "id": "xxx-...InfoPub",
    "success": false,
    "url": "",
    "error": "源文件获取失败：httpStatus:403..."
  }
]
```

业务侧按 `id` 将成功地址写回自己的业务表；失败项可记录日志或重新提交。

## 7. 文件命名与唯一性

- 每个任务都会生成独立目标对象名，格式为：`原文件名_<17位时间戳>.<扩展名>`；
- 例如 `资讯中心发文模版整理_20261217183032466.docx`；
- `fileName` 为空时使用 `id` 作为名称主体；
- `fileName`、`id` 都为空时，使用 `fileUrl` 的最后一段；
- 文件名中的 `/`、`\` 会被替换为 `_`；
- 同一批次内时间戳递增，不同任务不会得到相同对象名；
- 相同源文件如传入多个任务，也会分别上传并生成多个不同 URL。

## 8. base64 文件上传

### 8.1 单文件

```text
uploadBase64ToS3(base64Content, fileName)
```

入参：
- `base64Content`：文件内容，支持纯 base64 或 `data:...;base64,...` 格式；
- `fileName`：原文件名。

返回：目标访问地址；失败时抛出 `TransferCommonException`。

### 8.2 批量

```text
uploadBase64ToS3Batch(tasks, concurrency)
```

`Base64FileTask` 字段：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | String | 业务唯一标识，可空 |
| `fileName` | String | 原文件名，必填 |
| `base64Content` | String | 文件内容，必填 |

返回 `List<BatchFileResult>`，结构同批量迁移接口。

说明：
- base64 上传复用目标 OSS 配置和唯一命名规则；
- 不需要源 S3 的 `header`；
- base64 内容会先解码到临时文件再上传；
- base64 会增大请求内容体积，大文件建议优先使用 URL 下载方式。

## 9. 失败处理

- 单个文件失败不会中断整批，结果中对应任务的 `success=false`，`error` 给出原因；
- 批量接口不自动重试，业务侧可按失败结果重新提交失败任务；
- 目标 OSS 配置缺失时，接口会直接抛出 `TransferCommonException`，不会返回批量结果。

## 10. 兼容性

- `downloadFileUploadNos`、`downloadFileUploadNosExtendHttpMethod`、`downloadFile` 等旧接口行为保持不变；
- 仅主动调用新批量接口或 base64 上传接口的逻辑使用新链路；
- 旧接口不会自动获得新的大文件处理能力。

## 11. 上线前验证清单

1. 目标 OSS 的 `region` 是否需要配置；
2. `targetS3PathStyleAccessEnabled=false` 时上传是否正常；
3. 文件是否落在约定的 `targetS3SinkPath`（及 `targetS3AppId`）目录下；
4. 返回地址是否可长期访问，私有 bucket 是否需要平台路由或登录鉴权；
5. 大文件及实际并发下的内存、磁盘、耗时表现；
6. 源文件 403、目标上传失败等异常场景是否符合预期。
7. base64 文件上传的格式、文件大小和失败场景是否符合预期。

## 12. 注意事项

- 不要将 AK/SK 写入页面逻辑、代码仓库或交付文档；
- 不要使用未经确认的目标 URL 前缀写业务表；
- 不要在同一个批次中放入大批量任务；
- 不要同时用旧接口和服务端批量接口处理同一批数据，避免重复处理。
