# 对外网关第三方接入文档

## 1. 文档说明

本文档面向外部第三方系统开发人员，用于说明如何通过 `openapi-gateway` 调用开放接口。

网关负责完成以下能力：

| 能力 | 说明 |
|---|---|
| 身份识别 | 通过 `clientId` 识别第三方应用 |
| 签名验签 | 根据第三方应用配置的 `clientSecret` 和签名算法校验请求 |
| 方法路由 | 根据公共参数 `method` 查找真实业务接口并转发 |
| 参数透传 | 公共参数不透传，业务 query、请求体、请求头按规则透传 |
| 异常包装 | 网关自身异常统一包装为业务响应格式 |

业务方接口的正常响应由网关原样透传，不做二次包装。

## 2. 接入准备

接入前请向平台方申请以下信息：

| 参数 | 示例 | 说明 |
|---|---|---|
| 网关地址 | `http://127.0.0.1:18080/dispatch` | 由部署环境提供 |
| `clientId` | `demo-client` | 第三方应用标识 |
| `clientSecret` | `demo-secret` | 第三方应用密钥，请妥善保管 |
| 签名算法 | `MD5` | 平台为应用配置的签名算法 |
| 可调用方法 | `iot.device.page` | 平台授权给应用的开放方法编码 |

支持的签名算法：

| 算法 | 说明 |
|---|---|
| `MD5` | 对签名原文计算 MD5 |
| `SHA256` | 对签名原文计算 SHA-256 |
| `HMAC_SHA256` | 使用 `clientSecret` 作为 HMAC key 计算 HMAC-SHA256 |

## 3. 请求地址

所有第三方请求统一发送到网关入口：

```text
{gatewayUrl}?clientId=xxx&method=xxx&timestamp=xxx&sign=xxx
```

示例：

```text
http://127.0.0.1:18080/dispatch?clientId=demo-client&method=iot.device.page&timestamp=1783590958949&sign=ABCDEF
```

说明：

| 项 | 说明 |
|---|---|
| 网关入口路径 | 由部署方约定，当前联调示例为 `/dispatch` |
| HTTP Method | 网关沿用第三方原始请求方式，支持 `GET`、`POST` 等常规方式 |
| 实际业务路径 | 第三方不需要关心，由平台根据 `method` 配置路由 |

## 4. 公共 Query 参数

所有请求必须将公共参数放在 query 中。

| 参数 | 必填 | 是否参与签名 | 是否转发给业务方 | 说明 |
|---|---:|---:|---:|---|
| `clientId` | 是 | 否 | 否 | 第三方应用标识 |
| `method` | 是 | 是 | 否 | 开放方法编码，例如 `iot.device.page` |
| `timestamp` | 是 | 是 | 否 | 毫秒时间戳 |
| `sign` | 是 | 否 | 否 | 签名结果，统一大写 |
| `nonce` | 否 | 是 | 否 | 随机字符串，预留防重放 |

`timestamp` 默认允许 5 分钟误差。超过有效期后，网关会拒绝请求。

## 5. 业务参数规则

业务参数包括以下来源：

| 来源 | 是否支持 | 说明 |
|---|---:|---|
| query 参数 | 是 | 除公共参数外，其他 query 参数都视为业务参数 |
| JSON body | 是 | `Content-Type` 为 `application/json`，请求体根节点必须是 JSON 对象 |
| form body | 是 | `Content-Type` 为 `application/x-www-form-urlencoded` |
| multipart 文件上传 | 否 | 当前网关拒绝 multipart 请求 |
| JSON 数组根节点 | 否 | JSON body 根节点必须是对象 |

注意：

| 规则 | 说明 |
|---|---|
| 公共参数不透传 | `clientId`、`method`、`timestamp`、`sign`、`nonce` 不会转发给业务方 |
| 业务参数会透传 | 业务 query 参数和请求体会转发给业务方 |
| 请求头会透传 | 网关会过滤 hop-by-hop 请求头，其余请求头透传 |
| query 与 body 不能重名 | 如果 query 和 body 中存在同名业务参数，网关会拒绝请求 |
| GET 参数按字符串签名 | query 参数到达网关后都是字符串，签名时也应按字符串处理 |
| POST JSON 保留 JSON 类型 | JSON body 中数字、布尔值参与签名时保留原 JSON 类型 |

## 6. 签名规则

### 6.1 签名步骤

1. 收集业务参数。
2. 将公共参数中的 `method` 和 `timestamp` 加入签名参数。
3. 如果请求携带 `nonce`，也将 `nonce` 加入签名参数。
4. 按参数名进行字典序排序。
5. 将排序后的参数转为紧凑 JSON。
6. 在 JSON 前后拼接 `clientSecret`，得到签名原文。
7. 按应用配置的签名算法计算签名。
8. 将签名结果转为大写，作为 query 参数 `sign` 传给网关。

### 6.2 签名原文

签名参数 JSON 示例：

```json
{"method":"iot.device.page","nonce":"python-nonce-001","pageNum":"1","pageSize":"10","timestamp":"1783590958949"}
```

假设：

```text
clientSecret=demo-secret
```

则实际参与摘要计算的签名原文为：

```text
demo-secret{"method":"iot.device.page","nonce":"python-nonce-001","pageNum":"1","pageSize":"10","timestamp":"1783590958949"}demo-secret
```

### 6.3 JSON 序列化要求

| 要求 | 说明 |
|---|---|
| 字段顺序 | 按字段名升序排列 |
| 嵌套对象 | 对象内字段也必须按字段名升序递归排序 |
| 数组 | 数组元素顺序保持不变；如果数组元素是对象，对象内部字段仍需递归排序 |
| 空格 | 不应包含多余空格、换行 |
| 中文 | 使用 UTF-8 编码 |
| `null` | 默认保留，并按 JSON `null` 参与签名 |
| GET 数字参数 | 按字符串处理，例如 `"pageNum":"1"` |
| POST JSON 数字参数 | 保留数字类型，例如 `"temperature":26` |

嵌套对象示例：

```json
{
  "device": {
    "sn": "D1001",
    "type": "watch"
  },
  "method": "iot.device.update",
  "timestamp": "1783590958949"
}
```

上面的 `device` 对象内部也需要按 `sn`、`type` 的字段顺序生成 JSON。

关于 `null` 的处理，本接口约定为“保留并参与签名”。不建议调用方自行忽略 `null` 字段，否则可能与网关计算出的签名不一致。如果某个字段不希望参与签名，应在请求参数中完全不传该字段，而不是传 `null`。

## 7. GET 请求示例

### 7.1 业务场景

查询设备分页：

| 参数 | 值 |
|---|---|
| `method` | `iot.device.page` |
| 请求方式 | `GET` |
| 业务参数 | `pageNum=1&pageSize=10` |

### 7.2 参与签名参数

```json
{
  "method": "iot.device.page",
  "nonce": "python-nonce-001",
  "pageNum": "1",
  "pageSize": "10",
  "timestamp": "1783590958949"
}
```

紧凑 JSON：

```json
{"method":"iot.device.page","nonce":"python-nonce-001","pageNum":"1","pageSize":"10","timestamp":"1783590958949"}
```

### 7.3 请求示例

```http
GET /dispatch?clientId=demo-client&method=iot.device.page&timestamp=1783590958949&nonce=python-nonce-001&sign=D5CF69095A8FB2F231B9F19576F395EF&pageNum=1&pageSize=10 HTTP/1.1
Host: 127.0.0.1:18080
Authorization: Bearer {accessToken}
X-Request-Source: third-party
```

## 8. POST JSON 请求示例

### 8.1 业务场景

新增产品：

| 参数 | 值 |
|---|---|
| `method` | `iot.product.add` |
| 请求方式 | `POST` |
| `Content-Type` | `application/json` |

请求体：

```json
{
  "productCategory": 1,
  "productCode": "TEST",
  "productNameCn": "测试",
  "productNameEn": "test add",
  "status": 0
}
```

### 8.2 参与签名参数

```json
{
  "method": "iot.product.add",
  "nonce": "python-nonce-001",
  "productCategory": 1,
  "productCode": "TEST",
  "productNameCn": "测试",
  "productNameEn": "test add",
  "status": 0,
  "timestamp": "1783590958949"
}
```

紧凑 JSON：

```json
{"method":"iot.product.add","nonce":"python-nonce-001","productCategory":1,"productCode":"TEST","productNameCn":"测试","productNameEn":"test add","status":0,"timestamp":"1783590958949"}
```

### 8.3 请求示例

```http
POST /dispatch?clientId=demo-client&method=iot.product.add&timestamp=1783590958949&nonce=python-nonce-001&sign={SIGN} HTTP/1.1
Host: 127.0.0.1:18080
Content-Type: application/json
Authorization: Bearer {accessToken}

{"productCategory":1,"productCode":"TEST","productNameCn":"测试","productNameEn":"test add","status":0}
```

## 9. Python 签名示例

以下示例用于说明签名核心逻辑，实际联调脚本见：

```text
D:\WorkSpace\Python\guide\gateway_request_verify.py
```

```python
import hashlib
import hmac
import json
import time
import urllib.parse
import urllib.request


GATEWAY_URL = "http://127.0.0.1:18080/dispatch"
CLIENT_ID = "demo-client"
CLIENT_SECRET = "demo-secret"
ALGORITHM = "MD5"
NONCE = "python-nonce-001"


def canonicalize_value(value):
    if isinstance(value, dict):
        return {key: canonicalize_value(value[key]) for key in sorted(value)}
    if isinstance(value, list):
        return [canonicalize_value(item) for item in value]
    return value


def canonical_json(params):
    return json.dumps(canonicalize_value(params), ensure_ascii=False, separators=(",", ":"))


def build_sign(algorithm, client_secret, params):
    plain_json = canonical_json(params)
    plain_text = client_secret + plain_json + client_secret
    algorithm = algorithm.upper()
    if algorithm == "MD5":
        digest = hashlib.md5(plain_text.encode("utf-8")).hexdigest()
    elif algorithm == "SHA256":
        digest = hashlib.sha256(plain_text.encode("utf-8")).hexdigest()
    elif algorithm == "HMAC_SHA256":
        digest = hmac.new(
            client_secret.encode("utf-8"),
            plain_text.encode("utf-8"),
            hashlib.sha256,
        ).hexdigest()
    else:
        raise ValueError("unsupported algorithm: {}".format(algorithm))
    return digest.upper(), plain_json


def send_get():
    method = "iot.device.page"
    timestamp = str(int(time.time() * 1000))
    business_params = {
        "pageNum": "1",
        "pageSize": "10",
    }
    sign_params = dict(business_params)
    sign_params["method"] = method
    sign_params["timestamp"] = timestamp
    sign_params["nonce"] = NONCE
    sign, plain_json = build_sign(ALGORITHM, CLIENT_SECRET, sign_params)

    query = {
        "clientId": CLIENT_ID,
        "method": method,
        "timestamp": timestamp,
        "nonce": NONCE,
        "sign": sign,
    }
    query.update(business_params)
    url = GATEWAY_URL + "?" + urllib.parse.urlencode(query)
    request = urllib.request.Request(url=url, method="GET")

    print("签名原文 JSON:", plain_json)
    print("签名:", sign)
    with urllib.request.urlopen(request, timeout=10) as response:
        print(response.status)
        print(response.read().decode("utf-8"))
```

## 10. 响应格式

### 10.1 正常响应

业务接口正常响应由网关原样透传。

示例：

```json
{
  "code": 200,
  "msgCode": null,
  "title": null,
  "msg": "操作成功",
  "data": {
    "version": "0.1.1.4"
  }
}
```

### 10.2 网关异常响应

如果请求在网关层被拒绝，响应体统一为：

```json
{
  "code": 500,
  "msgCode": "SIGN_INVALID",
  "title": null,
  "msg": "Invalid signature",
  "data": null
}
```

字段说明：

| 字段 | 说明 |
|---|---|
| `code` | 业务响应码。网关异常当前统一返回 `500` |
| `msgCode` | 网关错误编码 |
| `title` | 标题，当前为 `null` |
| `msg` | 错误描述 |
| `data` | 错误数据，当前为 `null` |

HTTP 状态码仍保留语义，例如签名错误为 `401`，参数缺失为 `400`。

## 11. 常见错误码

| HTTP 状态码 | `msgCode` | 状态 | 说明 | 排查建议 |
|---:|---|---|---|---|
| 400 | `PARAM_MISSING` | 已启用 | 缺少公共 query 参数 | 检查 `clientId`、`method`、`timestamp`、`sign` |
| 400 | `PARAM_CONFLICT` | 已启用 | query 和 body 存在重复业务参数 | 移除重复参数，确保同名业务参数只出现在 query 或 body 中 |
| 400 | `INVALID_REQUEST` | 已启用 | 请求参数或请求体格式非法 | 检查 JSON body、form 编码、参数格式 |
| 400 | `CONFIG_INVALID` | 已启用 | 平台网关缓存配置格式非法 | 联系平台方检查 Redis 中应用配置或方法路由配置 |
| 400 | `ROUTE_TYPE_UNSUPPORTED` | 已启用 | 路由类型或路由配置不支持 | 联系平台方检查 method 路由配置 |
| 401 | `CLIENT_NOT_FOUND` | 已启用 | 未找到第三方应用配置 | 检查 `clientId` 是否正确，确认应用已由平台创建并同步缓存 |
| 401 | `TIMESTAMP_EXPIRED` | 已启用 | 时间戳过期 | 使用当前毫秒时间戳，确认调用方服务器时间同步 |
| 401 | `SIGN_INVALID` | 已启用 | 签名错误 | 对比签名参数、JSON 序列化、排序规则、签名算法和密钥 |
| 403 | `CLIENT_DISABLED` | 已启用 | 第三方应用已禁用 | 联系平台方启用应用 |
| 403 | `METHOD_NOT_AUTHORIZED` | 预留 | 当前应用未授权调用该 method | 联系平台方为应用授权对应开放方法 |
| 403 | `METHOD_AUTH_DISABLED` | 预留 | 当前应用的 method 授权已禁用 | 联系平台方启用应用方法授权 |
| 404 | `ROUTE_NOT_FOUND` | 已启用 | 未找到 method 路由 | 检查 `method` 是否正确，联系平台方配置开放方法路由 |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | 已启用 | 不支持的请求体类型 | 不要使用 multipart 上传，推荐使用 query、JSON body 或 form body |
| 429 | `RATE_LIMITED` | 预留 | 请求超过限流阈值 | 降低调用频率，或联系平台方调整应用/方法限流配置 |
| 500 | `GATEWAY_ERROR` | 已启用 | 网关内部异常 | 联系平台方排查网关日志 |

说明：

| 状态 | 含义 |
|---|---|
| 已启用 | 当前网关代码已经可能返回该错误码 |
| 预留 | 管理后台和网关后续启用授权、限流能力后返回 |

## 12. 联调排查清单

签名失败时优先检查以下内容：

| 检查项 | 说明 |
|---|---|
| `clientSecret` | 是否使用平台分配的正确密钥 |
| 签名算法 | 是否与平台配置一致 |
| 参数集合 | 是否只排除了 `clientId` 和 `sign`，并加入了 `method`、`timestamp`、`nonce` |
| GET 参数类型 | GET/query 参数是否按字符串参与签名 |
| POST JSON 类型 | JSON body 中数字、布尔是否保留原类型 |
| JSON 格式 | 是否紧凑 JSON，无多余空格和换行 |
| 字段排序 | 是否按字段名升序排序 |
| 签名大小写 | 传给网关的 `sign` 是否为大写 |
| 时间戳 | 是否为毫秒时间戳，且未超过 5 分钟 |
| 编码 | 请求 URL 和 JSON body 是否使用 UTF-8 |

建议联调时同时打印：

```text
签名参数 JSON
签名原文
签名结果
最终请求 URL
请求体
响应状态码和响应体
```

## 13. 安全建议

| 项 | 建议 |
|---|---|
| `clientSecret` | 只保存在服务端，不要下发到 App、小程序或浏览器前端 |
| HTTPS | 生产环境必须使用 HTTPS |
| 时间同步 | 调用方服务器建议启用 NTP 时间同步 |
| 日志脱敏 | 日志中不要明文打印 `clientSecret` 和完整 token |
| 重放防护 | 建议每次请求生成唯一 `nonce`，后续平台启用 nonce 防重放后可平滑接入 |
