# Contract: Plain HTTP API

Base URL：`http://127.0.0.1:<port>`（客户端默认 **25610**，专用服务端默认 **25611**；若开启发现文件则用其中的 `url`）。

## `GET /health`

- **Auth**: 无
- **200** JSON 示例：

```json
{
  "ok": true,
  "modId": "mcfusionagent",
  "modVersion": "0.1.0"
}
```

- 服务未启动：连接失败（无响应）。

## `POST /rpc`

- **Auth**: 必填 `Authorization: Bearer <token>`
- **Content-Type**: `application/json`
- **请求**:

```json
{
  "method": "fusion.capabilities",
  "params": {},
  "id": 1
}
```

- **成功 200**:

```json
{
  "id": 1,
  "result": {
    "modId": "mcfusionagent",
    "modVersion": "0.1.0",
    "side": "CLIENT",
    "bridge": { "listening": true, "port": 25610, "bind": "127.0.0.1" },
    "mods": {
      "jei": false,
      "complexityanalyzer": false,
      "mcpfabric": false
    },
    "tools": {
      "status": { "available": true },
      "items": { "available": false, "error": "NOT_IMPLEMENTED" },
      "recipes": { "available": false, "error": "NOT_IMPLEMENTED" },
      "cost": { "available": false, "error": "NOT_IMPLEMENTED" }
    }
  }
}
```

- **401**（缺/错 token）:

```json
{
  "id": null,
  "error": { "code": "UNAUTHORIZED", "message": "invalid or missing bearer token" }
}
```

- **未知 method**（已鉴权）:

```json
{
  "id": 1,
  "error": { "code": "METHOD_NOT_FOUND", "message": "unknown method" }
}
```

本 feature **仅**实现 `fusion.capabilities`。其它 `fusion.*` 返回 `METHOD_NOT_FOUND` 或 `NOT_IMPLEMENTED`（实现选定一种并保持测试一致）。

## 错误码（本 feature 使用）

| code | 含义 |
|------|------|
| UNAUTHORIZED | 鉴权失败 |
| METHOD_NOT_FOUND | 未知 RPC method |
| NOT_IMPLEMENTED | 方法/工具组尚未实现 |
| JEI_UNAVAILABLE | JEI 不在场（预留） |
| CA_UNAVAILABLE | Complexity Analyzer 不在场（预留） |
| INTERNAL | 未预期错误 |
