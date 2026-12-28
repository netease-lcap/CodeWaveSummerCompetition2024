# httpclient

简单http调用客户端。
接口异常时，返回的TransferCommonException类型。ide中可在服务端逻辑中，根据返回类型是否是TransferCommonException判断接口是否执行成功。
TransferCommonException中errorMsg包含了http状态码和返回信息。格式为："httpStatus:" + httpStatus + ",responseBody:" + responseBody（除exchangeV2）

# 接口详情
## LCAPHttpClient.exchange 数据格式为非form
@Deprecated
入参：
- url: 请求地址
- httpMethod: 请求方法
- header: 请求头
- body: 请求体（Map<String,String>格式，不支持form）

出参：第三方返回完整信息的String格式 || TransferCommonException异常

## LCAPHttpClient.exchangeV2 数据格式为非form，异常时返回http错误信息
入参：
- url: 请求地址
- httpMethod: 请求方法
- header: 请求头
- body: 请求体（Map<String,String>格式，不支持form）

出参：第三方返回完整信息的String格式  || TransferCommonException异常

## LCAPHttpClient.exchangeV3 数据格式为非form，异常时返回http错误信息
入参：
- url: 请求地址
- httpMethod: 请求方法
- header: 请求头
- body: 请求体（json String）

出参：第三方返回完整信息的String格式  || TransferCommonException异常

## LCAPHttpClient.exchangeWithoutUriEncode 数据格式为非form，url不编码
入参：
- url: 请求地址
- httpMethod: 请求方法
- header: 请求头
- body: 请求体（Map<String,String>格式，不支持form）

出参：第三方返回完整信息的String格式  || TransferCommonException异常

## LCAPHttpClient.exchangeAllBodyType 数据格式为String（包括json序列化）。支持证书校验忽略
入参：
- RequestParamAllBodyType：
  - url: 请求地址
  - httpMethod: 请求方法
  - header: 请求头
  - body: 请求体（String格式，不支持文件。示例：a=1&b=cc&d=aasd1231）
  - isIgnoreCrt:是否忽略证书校验

出参：第三方返回完整信息的String格式  || TransferCommonException异常

## LCAPHttpClient.exchangeCrtForm https请求忽略证书，form表单专用body为MultiValueMap
入参：
- requestParam：
  - url: 请求地址
  - httpMethod: 请求方法
  - header: 请求头
  - body: 请求体（Map<String,String>格式）
  - isIgnoreCrt:是否忽略证书校验

出参：第三方返回完整信息的String格式  || TransferCommonException异常

## LCAPHttpClient.exchangeCrt 数据格式为Map。支持证书校验忽略
入参：
- requestParam：
  - url: 请求地址
  - httpMethod: 请求方法
  - header: 请求头
  - body: 请求体（Map<String,String>格式，不支持form）
  - isIgnoreCrt:是否忽略证书校验

出参：第三方返回完整信息的String格式  || TransferCommonException异常

## LCAPHttpClient.downloadFileUploadNos 下载文件，并上传到nos
入参：
- fileUrl: 请求地址
- header: 请求头
默认get请求，body为空

出参：上传到nos的文件地址  || TransferCommonException异常

## LCAPHttpClient.uploadNosExchange 上传文件到nos，并调用第三方接口
入参：
- fileUrl: 文件地址（ide上传文件后返回，不包括域名）
- requestUrl: 当前请求地址（前端逻辑中使用js代码块window.location.href获取，目的是获取当前应用的域名）
- requestParam：
  - url: 请求地址
  - httpMethod: 请求方法
  - header: 请求头
  - body: 请求体（Map<String,String>格式，仅支持form）
  - isIgnoreCrt:是否忽略证书校验

出参：第三方返回完整信息的String格式  || TransferCommonException异常

## LCAPS3BatchClient.downloadFileUploadS3Batch 批量下载旧 S3 文件并直传目标 OSS

适用于旧 S3 → 客户自己的 S3 兼容 OSS 的批量迁移，不依赖平台文件存储连接器，也不读写业务表。

入参：
- tasks: 任务列表，每项为 BatchFileTask
  - id: 业务唯一标识，可空；为空时结果中用 fileUrl 代替
  - fileUrl: 源 S3 文件地址
  - fileName: 原文件名，主要用于取后缀和目标对象名，可空
  - header: 源 S3 请求头，需包含 Authorization、x-amz-date 等鉴权头
- concurrency: 并发数，可空，默认 3

出参：List<BatchFileResult>
- id: 任务标识
- success: 是否成功
- url: 成功时上传后的访问地址
- error: 失败原因

行为：
- 源端签名仍由调用方按原有 SigV2 逻辑生成，传入 header；
- 每个任务独立处理，不再按 fileUrl 去重；
- 每个任务生成唯一目标对象名：`原文件名_<17位时间戳>.<扩展名>`；`fileName` 为空时使用 `id`，再为空时使用 `fileUrl` 最后一段；
- 单条失败不影响整批；
- 临时文件在成功/失败后删除；
- 不读取业务表、不写业务表。

目标 OSS 配置项（由客户在运行环境配置，不写死在依赖库中）：

| 配置项 | 说明 |
| --- | --- |
| targetS3Endpoint | 目标 S3 兼容 OSS endpoint |
| targetS3Bucket | 目标 bucket |
| targetS3Region | 目标 region，默认 us-east-1 |
| targetS3AccessKey | 目标 OSS AK |
| targetS3SecretKey | 目标 OSS SK |
| targetS3SinkPath | 目标存储根目录，例如 zszqzxz |
| targetS3AppId | 目标应用目录，默认 /（表示不拼接应用目录） |
| targetS3UrlPrefix | 访问地址前缀，默认 /upload；也可配置为完整域名前缀 |
| targetS3PathStyleAccessEnabled | 是否使用 path-style，默认 false |

说明：
- 目标端使用 AWS S3 SDK 直传，已关闭 aws-chunked，使用标准 Content-Length PUT；
- 目标上传失败时只影响当前任务，结果中返回错误信息；
- 目前只支持 GET 方式读取源文件；自定义方法/body 的流式批量版本后续按需扩展。

## LCAPS3BatchClient.uploadBase64ToS3 / uploadBase64ToS3Batch 上传 base64 文件到目标 OSS

适用于 base64 文件内容直接转存到目标 OSS。目标 OSS 复用 `targetS3*` 配置，命名规则与批量迁移一致。

### 单文件

入参：
- base64Content: 文件内容，支持纯 base64 或 `data:...;base64,...` 格式
- fileName: 原文件名

出参：目标访问地址 || TransferCommonException异常

### 批量

入参：
- tasks: 任务列表，每项为 Base64FileTask
  - id: 业务唯一标识，可空
  - fileName: 原文件名
  - base64Content: 文件内容
- concurrency: 并发数，可空，默认 3

出参：List<BatchFileResult>，与批量迁移接口一致。

说明：
- base64 文件不做去重，每个任务都会生成独立目标对象名；
- base64 内容会先解码到临时文件再上传，成功后删除临时文件；
- base64 会增大请求内容体积，大文件建议优先使用 URL 下载迁移方式。
