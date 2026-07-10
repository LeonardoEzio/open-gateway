# 对外网关管理后台设计文档

## 1. 设计目标

对外网关 `openapi-gateway` 当前通过 `application.yml` 临时维护第三方应用和开放方法路由配置。后续管理后台需要把这些配置做成可维护页面，让网关可以从后台配置、数据库读模型或内部接口读取配置。

后台管理主要解决三个问题：

1. 第三方应用配置管理：颁发和维护 `clientId`、`clientSecret`、签名算法、启用状态。
2. 开放方法路由配置管理：维护外部 `method` 编码和实际 HTTP 转发地址之间的映射。
3. 应用方法授权管理：维护第三方应用可以调用哪些开放方法。
4. 配置缓存同步：后台配置新增、修改、删除、启用、禁用、重置密钥、授权变更后，需要同步更新 Redis 缓存，网关统一从 Redis 读取。

## 2. 功能范围

### 2.1 本阶段纳入设计

| 功能 | 说明 |
|---|---|
| 第三方应用列表 | 查看已接入第三方应用 |
| 第三方应用新增 | 创建第三方应用并颁发 `clientId`、`clientSecret` |
| 第三方应用编辑 | 修改名称、签名算法、启用状态、备注 |
| 第三方应用启用/禁用 | 控制第三方是否允许调用网关 |
| 第三方密钥重置 | 重新生成 `clientSecret` |
| 第三方应用授权方法 | 维护第三方应用可调用的开放方法 |
| 开放方法路由列表 | 查看 `method` 到路由目标和请求路径的映射 |
| 开放方法路由新增 | 新增可调用开放方法 |
| 开放方法路由编辑 | 修改路由目标、请求路径、备注 |
| 开放方法路由删除 | 删除未使用配置 |
| 限流配置预留 | 只做扩展设计，预留应用层面限流、接口层面限流 |
| Redis 缓存同步 | 配置变更后写入或删除 Redis 缓存 |

### 2.2 暂不纳入设计

| 功能 | 说明 |
|---|---|
| 请求日志后台查询 | 第一阶段日志只输出控制台和文件，不落库 |
| method 级启用/禁用 | 开放方法启停可后续扩展，当前通过应用方法授权关系控制可调用范围 |
| 限流执行 | 本阶段只做扩展设计和缓存结构预留，网关实际限流过滤器后续实现 |
| 内部服务调用 | 支持 `LB`，目标配置服务名，请求路径单独配置 |
| nonce 防重放开关 | 网关预留 `nonce`，第一阶段不强制唯一性校验 |

## 3. 菜单设计

推荐新增菜单：

```text
平台配置 / 开放网关
├── 第三方应用
├── 应用方法授权
└── 开放方法路由
```

也可以放在：

```text
系统管理 / 开放网关
├── 第三方应用
├── 应用方法授权
└── 开放方法路由
```

更推荐“平台配置 / 开放网关”，因为它更像平台接入能力，不是普通系统权限配置。

## 4. 第三方应用管理

### 4.1 页面目标

第三方应用页面用于维护外部调用方身份、签名密钥和签名算法。

网关收到请求后，通过 query 中的 `clientId` 查询第三方应用配置，获取：

- `clientSecret`
- 签名算法
- 启用状态
- 应用层面限流配置预留
- 已授权开放方法列表

然后进行验签、访问控制和后续限流判断。

### 4.2 列表筛选项

| 字段 | 控件 | 说明 |
|---|---|---|
| 第三方名称 | 输入框 | 支持模糊查询 |
| `clientId` | 输入框 | 支持精确或模糊查询 |
| 签名算法 | 下拉框 | `MD5`、`SHA256`、`HMAC_SHA256` |
| 启用状态 | 下拉框 | 启用、禁用 |
| 创建时间 | 日期范围 | 查询创建时间区间 |

### 4.3 列表字段

| 字段 | 说明 |
|---|---|
| 第三方名称 | 应用显示名称 |
| `clientId` | 第三方应用标识 |
| 签名算法 | 当前使用的签名算法 |
| 启用状态 | 启用/禁用 |
| 备注 | 管理说明 |
| 应用层面限流 | 预留展示项，前期可不展示或展示为未启用 |
| 授权方法数 | 当前已授权开放方法数量 |
| 创建时间 | 记录创建时间 |
| 更新时间 | 最近修改时间 |
| 操作 | 查看、编辑、授权方法、启用/禁用、重置密钥、删除 |

### 4.4 新增/编辑表单

| 字段 | 控件 | 必填 | 规则 |
|---|---|---:|---|
| 第三方名称 | 输入框 | 是 | 长度 2-64 |
| `clientId` | 输入框/自动生成 | 是 | 全局唯一，建议系统生成 |
| `clientSecret` | 输入框/自动生成 | 是 | 新增时生成，编辑时默认隐藏 |
| 签名算法 | 单选/下拉 | 是 | `MD5`、`SHA256`、`HMAC_SHA256` |
| 启用状态 | 开关 | 是 | 默认启用 |
| 应用层面限流配置 | 折叠区域 | 否 | 前期可隐藏或禁用，仅作为后续扩展预留 |
| 备注 | 文本域 | 否 | 长度 0-500 |

### 4.5 业务规则

| 规则 | 说明 |
|---|---|
| `clientId` 全局唯一 | 不能重复颁发给多个第三方 |
| `clientSecret` 不明文展示 | 列表和详情默认脱敏展示 |
| 重置密钥需要二次确认 | 重置后旧签名立即失效 |
| 禁用后拒绝调用 | 网关返回 `CLIENT_DISABLED` |
| 删除建议逻辑删除 | 方便保留审计记录 |
| 签名算法变更后立即生效 | 第三方需要同步更新签名规则 |
| 默认无开放方法权限 | 新增第三方应用后，需要显式授权开放方法才允许调用 |
| 应用层面限流预留 | 后续启用后，限制该应用所有 method 的总请求量 |
| 接口层面限流预留 | 后续启用后，限制某个 method 的请求量，可与应用层面限流同时生效 |

### 4.6 密钥生成建议

| 字段 | 建议 |
|---|---|
| `clientId` | 固定前缀 + 随机字符串，例如 `openapi_xxxxxxxxxxxx` |
| `clientSecret` | 至少 32 位随机字符串 |
| 存储方式 | 第一阶段可明文存储，生产建议加密存储或接密钥管理服务 |
| 展示方式 | 仅创建成功或重置成功时展示一次 |

## 5. 应用方法授权管理

### 5.1 页面目标

应用方法授权页面用于维护“第三方应用可以调用哪些开放方法”。开放方法路由仍然是全局定义，授权关系决定某个 `clientId` 是否允许调用某个 `method`。

网关收到请求后，建议校验顺序为：

1. 根据 `clientId` 查询第三方应用配置，确认应用存在且启用。
2. 验证请求签名和时间戳。
3. 根据 `clientId + method` 查询授权关系，确认该应用已被授权调用该开放方法。
4. 后续限流能力启用后，校验应用层面限流和接口层面限流。
5. 从该 `clientId` 对应的开放方法路由集合缓存中，根据 `method` 获取路由配置并转发请求。

### 5.2 页面入口

建议提供两个入口：

| 入口 | 说明 |
|---|---|
| 第三方应用列表操作列：授权方法 | 从某个应用进入，维护该应用可调用的 method |
| 独立菜单：应用方法授权 | 支持按应用、method、启用状态查询所有授权关系 |

第三方应用详情页也建议增加“已授权方法”标签页，便于查看该应用当前可调用能力。

### 5.3 列表筛选项

| 字段 | 控件 | 说明 |
|---|---|---|
| 第三方应用 | 下拉/远程搜索 | 按应用筛选 |
| `clientId` | 输入框 | 支持精确或模糊查询 |
| 方法编码 | 输入框 | 支持模糊查询 |
| 授权状态 | 下拉框 | 启用、禁用 |
| 是否启用接口层面限流 | 下拉框 | 预留筛选项，前期可不展示 |
| 创建时间 | 日期范围 | 查询创建时间区间 |

### 5.4 列表字段

| 字段 | 说明 |
|---|---|
| 第三方名称 | 应用显示名称 |
| `clientId` | 第三方应用标识 |
| 方法编码 | 授权调用的 `method` |
| 路由类型 | `HTTP` 或 `LB` |
| 授权状态 | 启用/禁用 |
| 接口层面限流 | 预留展示项，前期可不展示或展示为未启用 |
| 备注 | 授权说明 |
| 创建时间 | 授权创建时间 |
| 更新时间 | 最近修改时间 |
| 操作 | 编辑、启用/禁用、删除 |

### 5.5 新增/编辑表单

| 字段 | 控件 | 必填 | 规则 |
|---|---|---:|---|
| 第三方应用 | 下拉/远程搜索 | 是 | 只能选择未删除应用 |
| 开放方法 | 多选/穿梭框 | 是 | 批量授权时可选择多个 method |
| 授权状态 | 开关 | 是 | 默认启用 |
| 接口层面限流配置 | 折叠区域 | 否 | 前期可隐藏或禁用，仅作为后续扩展预留 |
| 备注 | 文本域 | 否 | 长度 0-500 |

### 5.6 授权与限流规则

| 规则 | 说明 |
|---|---|
| 应用与 method 唯一 | 同一个 `clientId + method` 只能存在一条授权关系 |
| 未授权拒绝调用 | 网关返回 `METHOD_NOT_AUTHORIZED` |
| 授权禁用拒绝调用 | 网关返回 `METHOD_AUTH_DISABLED` |
| 删除开放方法前检查授权关系 | 如果已有应用授权该 method，建议禁止物理删除或提示影响 |
| 删除第三方应用同步删除授权缓存 | 应用删除后应删除其应用缓存和授权缓存 |
| 应用层面限流预留 | 例如限制某应用 60 秒最多 1000 次请求 |
| 接口层面限流预留 | 例如限制某 method 60 秒最多 100 次请求 |
| 两级限流后续同时生效 | 后续实现时建议先过应用层面限流，再过接口层面限流，任一超限即拒绝 |

## 6. 开放方法路由管理

### 6.1 页面目标

开放方法路由页面用于维护外部方法编码 `method`、路由目标和真实请求路径之间的映射。

第三方请求示例：

```text
/gateway?clientId=xxx&method=bed.temperature.set&timestamp=1783500000000&sign=XXX
```

网关根据 `method=bed.temperature.set` 查询到路由配置，例如：

```text
routeType=HTTP, target=http://127.0.0.1:19090, requestUrl=/api/bed/temperature
```

然后将请求转发到 `http://127.0.0.1:19090/api/bed/temperature`。

### 6.2 列表筛选项

| 字段 | 控件 | 说明 |
|---|---|---|
| 方法编码 | 输入框 | 支持模糊查询 |
| 路由类型 | 下拉框 | `HTTP`、`LB` |
| 路由目标 | 输入框 | 支持模糊查询，HTTP 为服务器 IP/域名，LB 为服务名 |
| 请求路径 | 输入框 | 支持模糊查询 |
| 创建时间 | 日期范围 | 查询创建时间区间 |

### 6.3 列表字段

| 字段 | 说明 |
|---|---|
| 方法编码 | 外部调用使用的 `method` |
| 路由类型 | `HTTP` 或 `LB` |
| 路由目标 | HTTP 为服务器 IP/域名，LB 为服务名 |
| 请求路径 | 实际请求路径 |
| 备注 | 接口用途说明 |
| 创建时间 | 记录创建时间 |
| 更新时间 | 最近修改时间 |
| 操作 | 查看、编辑、删除 |

### 6.4 新增/编辑表单

| 字段 | 控件 | 必填 | 规则 |
|---|---|---:|---|
| 方法编码 | 输入框 | 是 | 格式如 `aaa.bbbb.ccc` |
| 路由类型 | 下拉框 | 是 | `HTTP`、`LB` |
| 路由目标 | 输入框 | 是 | `HTTP` 填服务器 IP/域名，`LB` 填服务名 |
| 请求路径 | 输入框 | 是 | 以 `/` 开头，例如 `/api/bed/temperature` |
| 备注 | 文本域 | 否 | 长度 0-500 |

### 6.5 方法编码规则

| 规则 | 示例 |
|---|---|
| 使用小写英文、数字、点号 | `bed.temperature.set` |
| 至少三段 | `aaa.bbbb.ccc` |
| 不允许空格 | 不允许 `bed temperature set` |
| 不允许特殊符号 | 不允许 `bed/temp/set` |
| 全局唯一 | 同一个 method 只能配置一条路由 |

### 6.6 路由规则

| 规则 | 说明 |
|---|---|
| 支持 HTTP 请求调用 | `routeType=HTTP`，`target` 配置服务器 IP 或域名，`requestUrl` 配置请求路径 |
| 支持内部服务调用 | `routeType=LB`，`target` 配置服务名，`requestUrl` 配置请求路径 |
| 不配置 HTTP Method | 网关沿用第三方原始请求的 HTTP Method |
| 真实目标地址组装 | `HTTP` 组装为 `target + requestUrl`，`LB` 组装为 `lb://target + requestUrl` |
| 公共参数不转发 | `clientId`、`method`、`timestamp`、`sign`、`nonce` 不转发 |
| 业务参数透传 | query、form、JSON body 透传 |
| 请求头透传 | 过滤 hop-by-hop 头后透传 |
| 响应透传 | 状态码、响应头、响应体透传业务方响应 |

## 7. 数据库表设计建议

### 7.1 第三方应用表

表名建议：`open_gateway_client`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| `id` | bigint | 是 | 主键 |
| `client_name` | varchar(64) | 是 | 第三方名称 |
| `client_id` | varchar(64) | 是 | 第三方应用标识，唯一 |
| `client_secret` | varchar(256) | 是 | 第三方密钥 |
| `signature_algorithm` | varchar(32) | 是 | 签名算法 |
| `enabled` | tinyint | 是 | 是否启用，1 启用，0 禁用 |
| `rate_limit_enabled` | tinyint | 是 | 应用层面限流预留字段，1 启用，0 禁用 |
| `rate_limit_window_seconds` | int | 否 | 应用层面限流时间窗口，单位秒，预留 |
| `rate_limit_count` | int | 否 | 应用层面限流阈值，预留 |
| `remark` | varchar(500) | 否 | 备注 |
| `create_by` | varchar(64) | 否 | 创建人 |
| `create_time` | datetime | 是 | 创建时间 |
| `update_by` | varchar(64) | 否 | 更新人 |
| `update_time` | datetime | 否 | 更新时间 |
| `deleted` | tinyint | 是 | 逻辑删除标记 |

索引建议：

```sql
unique key uk_open_gateway_client_id (client_id)
```

### 7.2 开放方法路由表

表名建议：`open_gateway_method_route`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| `id` | bigint | 是 | 主键 |
| `method_code` | varchar(128) | 是 | 方法编码，唯一 |
| `route_type` | varchar(32) | 是 | 路由类型，`HTTP` 或 `LB` |
| `target` | varchar(256) | 是 | 路由目标，HTTP 为服务器 IP/域名，LB 为服务名 |
| `request_url` | varchar(512) | 是 | 请求路径 |
| `remark` | varchar(500) | 否 | 备注 |
| `create_by` | varchar(64) | 否 | 创建人 |
| `create_time` | datetime | 是 | 创建时间 |
| `update_by` | varchar(64) | 否 | 更新人 |
| `update_time` | datetime | 否 | 更新时间 |
| `deleted` | tinyint | 是 | 逻辑删除标记 |

索引建议：

```sql
unique key uk_open_gateway_method_code (method_code)
```

### 7.3 应用方法授权表

表名建议：`open_gateway_client_method`

| 字段 | 类型 | 必填 | 说明 |
|---|---|---:|---|
| `id` | bigint | 是 | 主键 |
| `client_id` | varchar(64) | 是 | 第三方应用标识 |
| `method_code` | varchar(128) | 是 | 方法编码 |
| `enabled` | tinyint | 是 | 授权是否启用，1 启用，0 禁用 |
| `rate_limit_enabled` | tinyint | 是 | 接口层面限流预留字段，1 启用，0 禁用 |
| `rate_limit_window_seconds` | int | 否 | 接口层面限流时间窗口，单位秒，预留 |
| `rate_limit_count` | int | 否 | 接口层面限流阈值，预留 |
| `remark` | varchar(500) | 否 | 授权说明 |
| `create_by` | varchar(64) | 否 | 创建人 |
| `create_time` | datetime | 是 | 创建时间 |
| `update_by` | varchar(64) | 否 | 更新人 |
| `update_time` | datetime | 否 | 更新时间 |
| `deleted` | tinyint | 是 | 逻辑删除标记 |

索引建议：

```sql
unique key uk_open_gateway_client_method (client_id, method_code)
key idx_open_gateway_client_method_client_id (client_id)
key idx_open_gateway_client_method_method_code (method_code)
```

说明：

| 项 | 说明 |
|---|---|
| 不直接使用数据库外键 | 便于跨模块部署和逻辑删除，业务层负责一致性校验 |
| `client_id` 冗余存储 | 网关请求天然携带 `clientId`，Redis key 可直接使用 |
| `method_code` 冗余存储 | 网关请求天然携带 `method`，Redis key 可直接使用 |

## 8. 接口设计建议

### 8.1 第三方应用管理接口

| 接口 | 方法 | 说明 |
|---|---|---|
| `/system/open-gateway/client/list` | GET | 分页查询第三方应用 |
| `/system/open-gateway/client/{id}` | GET | 获取第三方应用详情 |
| `/system/open-gateway/client` | POST | 新增第三方应用 |
| `/system/open-gateway/client` | PUT | 编辑第三方应用 |
| `/system/open-gateway/client/{id}` | DELETE | 删除第三方应用 |
| `/system/open-gateway/client/{id}/status` | PUT | 启用/禁用第三方应用 |
| `/system/open-gateway/client/{id}/secret/reset` | PUT | 重置 `clientSecret` |
| `/system/open-gateway/client/{id}/methods` | GET | 查询第三方应用已授权方法 |

### 8.2 应用方法授权管理接口

| 接口 | 方法 | 说明 |
|---|---|---|
| `/system/open-gateway/client-method/list` | GET | 分页查询应用方法授权关系 |
| `/system/open-gateway/client-method/{id}` | GET | 获取授权详情 |
| `/system/open-gateway/client-method` | POST | 新增应用方法授权，支持批量 method |
| `/system/open-gateway/client-method` | PUT | 编辑授权状态，限流配置字段仅预留 |
| `/system/open-gateway/client-method/{id}` | DELETE | 删除应用方法授权 |
| `/system/open-gateway/client-method/{id}/status` | PUT | 启用/禁用应用方法授权 |

### 8.3 开放方法路由管理接口

| 接口 | 方法 | 说明 |
|---|---|---|
| `/system/open-gateway/route/list` | GET | 分页查询开放方法路由 |
| `/system/open-gateway/route/{id}` | GET | 获取开放方法路由详情 |
| `/system/open-gateway/route` | POST | 新增开放方法路由 |
| `/system/open-gateway/route` | PUT | 编辑开放方法路由 |
| `/system/open-gateway/route/{id}` | DELETE | 删除开放方法路由 |

### 8.4 网关配置读取接口

如果 `openapi-gateway` 不直接连后台数据库，建议后台提供只读接口：

| 接口 | 方法 | 说明 |
|---|---|---|
| `/internal/open-gateway/client/{clientId}` | GET | 根据 `clientId` 查询第三方应用配置 |
| `/internal/open-gateway/client/{clientId}/route/{method}` | GET | 根据 `clientId + method` 查询该应用已授权的开放方法路由配置 |

第三方应用返回示例：

```json
{
  "clientId": "openapi_xxxxx",
  "clientSecret": "******",
  "signatureAlgorithm": "MD5",
  "enabled": true,
  "rateLimit": {
    "enabled": true,
    "windowSeconds": 60,
    "limit": 1000
  }
}
```

应用开放方法路由返回示例：

```json
{
  "clientId": "openapi_xxxxx",
  "method": "bed.temperature.set",
  "enabled": true,
  "routeType": "HTTP",
  "target": "http://127.0.0.1:19090",
  "requestUrl": "/api/bed/temperature",
  "rateLimit": {
    "enabled": false,
    "windowSeconds": 60,
    "limit": 100
  }
}
```

开放方法路由基础配置示例：

```json
{
  "method": "bed.temperature.set",
  "routeType": "HTTP",
  "target": "http://127.0.0.1:19090",
  "requestUrl": "/api/bed/temperature"
}
```

内部服务调用返回示例：

```json
{
  "method": "bed.temperature.set",
  "routeType": "LB",
  "target": "openapi-service",
  "requestUrl": "/api/bed/temperature"
}
```

## 9. 权限标识建议

| 菜单/按钮 | 权限标识 |
|---|---|
| 第三方应用查询 | `openGateway:client:list` |
| 第三方应用详情 | `openGateway:client:query` |
| 第三方应用新增 | `openGateway:client:add` |
| 第三方应用编辑 | `openGateway:client:edit` |
| 第三方应用删除 | `openGateway:client:remove` |
| 第三方应用启用/禁用 | `openGateway:client:status` |
| 第三方应用重置密钥 | `openGateway:client:resetSecret` |
| 应用方法授权查询 | `openGateway:clientMethod:list` |
| 应用方法授权详情 | `openGateway:clientMethod:query` |
| 应用方法授权新增 | `openGateway:clientMethod:add` |
| 应用方法授权编辑 | `openGateway:clientMethod:edit` |
| 应用方法授权删除 | `openGateway:clientMethod:remove` |
| 应用方法授权启用/禁用 | `openGateway:clientMethod:status` |
| 开放方法路由查询 | `openGateway:route:list` |
| 开放方法路由详情 | `openGateway:route:query` |
| 开放方法路由新增 | `openGateway:route:add` |
| 开放方法路由编辑 | `openGateway:route:edit` |
| 开放方法路由删除 | `openGateway:route:remove` |

## 10. 字典设计建议

### 10.1 签名算法字典

字典类型：`open_gateway_signature_algorithm`

| 字典值 | 字典标签 |
|---|---|
| `MD5` | MD5 |
| `SHA256` | SHA256 |
| `HMAC_SHA256` | HMAC-SHA256 |

### 10.2 路由类型字典

字典类型：`open_gateway_route_type`

| 字典值 | 字典标签 |
|---|---|
| `HTTP` | HTTP 转发 |
| `LB` | 服务内部调用 |

`LB` 已支持，目标配置服务名，请求路径单独配置。

## 11. Redis 缓存设计

### 11.1 缓存设计原则

| 原则 | 说明 |
|---|---|
| 客户端信息单独缓存 | 第三方应用基础信息仍使用 `openapi:gateway:client:{clientId}` 一个 key 存储 |
| 客户端路由集合按客户端缓存 | 某个客户端已授权的开放方法路由，统一写入 `openapi:gateway:client-routes:{clientId}` |
| 不单独缓存全局 method 路由 | 不再使用 `openapi:gateway:route:{method}` 这种一个 method 一个缓存 key 的方式 |
| 网关按 `clientId + method` 读取 | 网关先根据 `clientId` 找到客户端路由集合 key，再根据 `method` 读取 Hash field |
| 授权和路由合并给网关 | 客户端路由集合中的每个 method value 同时包含授权状态、路由配置和接口层面限流预留配置 |
| 限流只预留不执行 | 前期缓存结构保留应用层面、接口层面限流字段，网关限流过滤器后续再实现 |

### 11.2 缓存写入时机

| 后台操作 | Redis 动作 |
|---|---|
| 新增第三方应用 | 写入 `openapi:gateway:client:{clientId}` |
| 编辑第三方应用 | 覆盖写入 `openapi:gateway:client:{clientId}` |
| 启用/禁用第三方应用 | 覆盖写入 `openapi:gateway:client:{clientId}` |
| 重置密钥 | 覆盖写入 `openapi:gateway:client:{clientId}` |
| 删除第三方应用 | 删除 `openapi:gateway:client:{clientId}`，并删除 `openapi:gateway:client-routes:{clientId}` |
| 新增应用方法授权 | 写入或刷新 `openapi:gateway:client-routes:{clientId}` 中对应 method 字段 |
| 编辑应用方法授权 | 覆盖刷新 `openapi:gateway:client-routes:{clientId}` 中对应 method 字段 |
| 启用/禁用应用方法授权 | 覆盖刷新 `openapi:gateway:client-routes:{clientId}` 中对应 method 字段 |
| 删除应用方法授权 | 删除 `openapi:gateway:client-routes:{clientId}` 中对应 method 字段 |
| 新增开放方法路由 | 不单独写路由缓存；只在授权给客户端后写入对应客户端路由集合 |
| 编辑开放方法路由 | 刷新所有已授权该 method 的 `openapi:gateway:client-routes:{clientId}` 中对应 method 字段 |
| 删除开放方法路由 | 删除所有客户端路由集合中对应 method 字段，或先禁用相关授权 |

### 11.3 第三方应用缓存

缓存 key：

```text
openapi:gateway:client:{clientId}
```

示例：

```text
openapi:gateway:client:demo-client
```

缓存 value：

```json
{
  "clientId": "demo-client",
  "clientSecret": "demo-secret",
  "algorithm": "MD5",
  "enabled": true,
  "rateLimit": {
    "enabled": false,
    "windowSeconds": null,
    "limit": null
  }
}
```

说明：

| 字段 | 说明 |
|---|---|
| `rateLimit.enabled` | 应用层面限流预留开关，前期默认为 `false` |
| `rateLimit.windowSeconds` | 应用层面限流时间窗口，前期可为 `null` |
| `rateLimit.limit` | 时间窗口内允许的最大请求数，前期可为 `null` |

### 11.4 客户端开放方法路由集合缓存

缓存类型建议使用 Redis Hash。

缓存 key：

```text
openapi:gateway:client-routes:{clientId}
```

示例：

```text
openapi:gateway:client-routes:demo-client
```

Hash field：

```text
{method}
```

示例：

```text
demo.echo
```

Hash value：

```json
{
  "clientId": "demo-client",
  "method": "demo.echo",
  "enabled": true,
  "routeType": "HTTP",
  "target": "http://127.0.0.1:19090",
  "requestUrl": "/echo",
  "rateLimit": {
    "enabled": false,
    "windowSeconds": null,
    "limit": null
  }
}
```

内部服务调用 Hash value：

```json
{
  "clientId": "demo-client",
  "method": "demo.internal.echo",
  "enabled": true,
  "routeType": "LB",
  "target": "openapi-service",
  "requestUrl": "/internal/echo",
  "rateLimit": {
    "enabled": false,
    "windowSeconds": null,
    "limit": null
  }
}
```

说明：

| 字段 | 说明 |
|---|---|
| `enabled` | 该应用是否允许调用该 method |
| `routeType`、`target`、`requestUrl` | 该应用已授权 method 的实际路由配置 |
| `rateLimit.enabled` | 接口层面限流预留开关，前期默认为 `false` |
| `rateLimit.windowSeconds` | 接口层面限流时间窗口，前期可为 `null` |
| `rateLimit.limit` | 时间窗口内允许该接口的最大请求数，前期可为 `null` |

网关读取方式：

```text
HGET openapi:gateway:client-routes:{clientId} {method}
```

也就是说，网关收到 `clientId=demo-client&method=demo.echo` 后，只需要根据 `clientId` 定位一个客户端路由集合 key，再根据 `method` 读取 Hash field 即可，不需要访问 `openapi:gateway:route:{method}` 这种单独路由缓存。

### 11.5 缓存策略建议

| 项 | 建议 |
|---|---|
| TTL | 不设置过期时间，由后台配置变更主动更新 |
| 写入方式 | 后台数据库事务成功后写 Redis |
| 删除方式 | 第三方应用删除时删除客户端 key 和客户端路由集合 key；授权或路由删除时删除对应 Hash field |
| 网关读取方式 | 网关通过响应式 Redis 客户端只读 Redis，不直接访问后台数据库 |
| 缓存缺失 | 客户端 key 缺失返回 `CLIENT_NOT_FOUND`；客户端路由集合中 method field 缺失返回 `METHOD_NOT_AUTHORIZED` 或 `ROUTE_NOT_FOUND` |
| 缓存 JSON 错误 | 网关返回配置错误，并打印错误日志 |
| 客户端路由集合一致性 | 应用、开放方法、授权关系任一变更后，都需要刷新受影响客户端的路由集合 Hash field |

## 12. 与网关服务的对接边界

`openapi-gateway` 不应该依赖管理后台页面实现细节，只依赖稳定的配置读取能力。

推荐在网关侧抽象配置读取接口：

```text
GatewayConfigProvider
├── findClientByClientId(clientId)
└── findClientRouteByClientIdAndMethod(clientId, method)
```

当前配置来源：

```text
Redis
```

后台模块最终放在 `openapi-admin`、`openapi-system` 或独立配置服务中，都不影响网关主流程，只要它们按约定维护 Redis 缓存即可。

## 13. 校验规则汇总

| 对象 | 字段 | 校验规则 |
|---|---|---|
| 第三方应用 | 第三方名称 | 必填，长度 2-64 |
| 第三方应用 | `clientId` | 必填，全局唯一 |
| 第三方应用 | `clientSecret` | 必填，长度建议不少于 32 |
| 第三方应用 | 签名算法 | 必填，只能是已支持算法 |
| 第三方应用 | 启用状态 | 必填 |
| 第三方应用 | 应用层面限流窗口 | 预留，启用限流时必填，必须大于 0 |
| 第三方应用 | 应用层面限流阈值 | 预留，启用限流时必填，必须大于 0 |
| 应用方法授权 | 第三方应用 | 必填，应用必须存在且未删除 |
| 应用方法授权 | 方法编码 | 必填，开放方法必须存在且未删除 |
| 应用方法授权 | 授权关系 | 同一 `clientId + method` 唯一 |
| 应用方法授权 | 接口层面限流窗口 | 预留，启用限流时必填，必须大于 0 |
| 应用方法授权 | 接口层面限流阈值 | 预留，启用限流时必填，必须大于 0 |
| 开放方法路由 | 方法编码 | 必填，全局唯一，格式 `aaa.bbbb.ccc` |
| 开放方法路由 | 路由类型 | 必填，只允许 `HTTP` 或 `LB` |
| 开放方法路由 | 路由目标 | 必填，`HTTP` 为服务器 IP/域名，`LB` 为服务名 |
| 开放方法路由 | 请求路径 | 必填，以 `/` 开头 |

## 14. 操作风险提示

| 操作 | 风险 | 建议 |
|---|---|---|
| 禁用第三方应用 | 该第三方所有请求立即失败 | 操作前二次确认 |
| 重置密钥 | 旧密钥立即失效 | 创建操作日志，并仅展示新密钥一次 |
| 修改签名算法 | 第三方需要同步调整签名实现 | 操作前提示影响 |
| 删除应用方法授权 | 该应用调用对应 method 会立即失败 | 操作前确认调用方是否仍在使用 |
| 禁用应用方法授权 | 该应用调用对应 method 会立即失败 | 操作前提示影响 |
| 调小限流阈值 | 后续启用限流后，请求可能出现限流失败 | 操作前确认业务峰值 |
| 修改路由目标或请求路径 | 请求会转发到新地址 | 操作前确认目标环境 |
| 删除 method 路由 | 相关第三方请求会返回路由不存在 | 建议逻辑删除或保留操作日志 |

## 15. 后续扩展方向

| 扩展项 | 说明 |
|---|---|
| method 级授权 | 已纳入应用方法授权设计，可继续扩展批量导入、审批流 |
| 应用与接口限流 | 已预留应用层面、接口层面配置字段和缓存结构，后续在网关实现响应式限流过滤器 |
| nonce 防重放 | 开启 `clientId + nonce` 5 分钟内不可重复 |
| 请求日志查询 | 将网关日志落库或接入 ELK |
| 路由版本管理 | 同一个 method 支持灰度或版本切换 |
| 配置缓存刷新 | 网关缓存配置，通过消息或接口刷新 |
| 内部服务调用 | 已支持 `LB` 服务名和请求路径拆分配置，后续可补充服务发现治理策略 |
