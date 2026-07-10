# openapi-gateway

`openapi-gateway` is a standalone Spring Cloud Gateway project for external third-party access.

## Scope

- Validates third-party signatures.
- Routes requests by `method` code.
- Logs request and response data to console and file.
- Uses in-memory mock client and route configuration by default.
- Can switch to Redis cache later with Spring reactive Redis client.

## Documents

- [第三方接入文档](docs/external-integration-guide-zh.md)
- [管理后台设计文档](docs/admin-config-design-zh.md)

## Public Query Parameters

All gateway requests must carry these query parameters:

| Name | Required | Forwarded | Participates In Signature |
|---|---:|---:|---:|
| `clientId` | Yes | No | No |
| `method` | Yes | No | Yes |
| `timestamp` | Yes | No | Yes |
| `sign` | Yes | No | No |
| `nonce` | No | No | Yes, when present |

`timestamp` uses milliseconds and is valid within 5 minutes by default.

## Signature Rule

1. Collect business query parameters, form parameters, or JSON object body fields.
2. Remove public query parameters.
3. Add `method` and `timestamp`.
4. Add `nonce` when it is present.
5. Sort all parameters by dictionary order.
6. Convert sorted parameters to compact JSON.
7. Build plain text as `clientSecret + canonicalJson + clientSecret`.
8. Sign with the configured algorithm.
9. Convert the signature to uppercase before comparison.

Supported algorithms:

- `MD5`
- `SHA256`
- `HMAC_SHA256`

For `HMAC_SHA256`, the HMAC key is `clientSecret`, and the HMAC message is still `clientSecret + canonicalJson + clientSecret`.

## Supported Request Bodies

| Content Type | Supported | Rule |
|---|---:|---|
| `application/json` | Yes | Root node must be a JSON object |
| `application/x-www-form-urlencoded` | Yes | Fields participate in signing |
| query only | Yes | Business query parameters participate in signing |
| `multipart/form-data` | No | Rejected by the gateway |
| JSON root array | No | Rejected by the gateway |

If query and body contain the same business parameter name, the gateway rejects the request.

## Configuration Source

Default local source:

```yaml
openapi:
  gateway:
    config:
      source: memory
```

Redis source:

```yaml
openapi:
  gateway:
    config:
      source: redis
```

## In-Memory Mock Data

Mock clients:

| clientId | clientSecret | algorithm |
|---|---|---|
| `demo-client` | `demo-secret` | `MD5` |
| `demo-sha256-client` | `demo-secret` | `SHA256` |
| `demo-hmac-client` | `demo-secret` | `HMAC_SHA256` |

Mock routes:

| method | routeType | target | requestUrl |
|---|---|---|---|
| `demo.echo` | `HTTP` | `http://127.0.0.1:19090` | `/echo` |
| `demo.internal.echo` | `LB` | `openapi-service` | `/internal/echo` |

## Redis Cache Configuration

The admin system writes gateway configuration to Redis after every create, update, delete, enable, disable, or secret reset operation.

Client cache key:

```text
openapi:gateway:client:{clientId}
```

Client cache value:

```json
{
  "clientId": "demo-client",
  "clientSecret": "demo-secret",
  "algorithm": "MD5",
  "enabled": true
}
```

Client route cache key:

```text
openapi:gateway:client-routes:{clientId}
```

Client route cache type:

```text
Redis Hash
```

Hash field:

```text
{method}
```

Hash value:

```json
{
  "clientId": "demo-client",
  "method": "demo.echo",
  "enabled": true,
  "routeType": "HTTP",
  "target": "http://127.0.0.1:19090",
  "requestUrl": "/echo"
}
```

Internal service route value:

```json
{
  "clientId": "demo-client",
  "method": "demo.internal.echo",
  "enabled": true,
  "routeType": "LB",
  "target": "openapi-service",
  "requestUrl": "/internal/echo"
}
```

Supported route types:

- `HTTP`: `target` is the HTTP server IP or domain. If it has no scheme, the gateway uses `http://` by default.
- `LB`: `target` is the internal service name, and Spring Cloud LoadBalancer resolves the service instance.

## Local Configuration Example

```yaml
spring:
  redis:
    host: 127.0.0.1
    port: 6379
    database: 0
```

## Logging

Logs are written to:

- Console
- `logs/openapi-gateway.log`

Sensitive fields are masked before logging. Defaults include `password`, `token`, `clientSecret`, `mobile`, `phone`, and `idCard`.

## Run

```bash
mvn test
mvn spring-boot:run
```
