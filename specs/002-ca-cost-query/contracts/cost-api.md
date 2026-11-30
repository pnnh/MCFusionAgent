# Contract: Cost API

鉴权与 `/rpc`、`/mcp` 同 001。

## `fusion.cost.status` / MCP `fusion_cost_status`

请求 params：`{}`

成功 result 示例：

```json
{
  "present": true,
  "available": true,
  "ready": true,
  "modId": "complexityanalyzer",
  "side": "SERVER"
}
```

## `fusion.cost.get` / MCP `fusion_get_cost`

请求：

```json
{ "method": "fusion.cost.get", "params": { "item": "minecraft:diamond" }, "id": 1 }
```

成功（有效成本）：

```json
{
  "id": 1,
  "result": {
    "item": "minecraft:diamond",
    "ready": true,
    "valid": true,
    "score": 12.5,
    "tier": "SIMPLE",
    "error": null
  }
}
```

未就绪（HTTP 仍 200 + error 信封，或 result.valid=false——**本契约选定：RPC `error` 信封**）：

```json
{
  "id": 1,
  "error": { "code": "CA_NOT_READY", "message": "Complexity Analyzer analysis not ready" }
}
```

未安装：

```json
{
  "id": 1,
  "error": { "code": "CA_UNAVAILABLE", "message": "Complexity Analyzer not present" }
}
```

物品不存在：

```json
{
  "id": 1,
  "error": { "code": "ITEM_NOT_FOUND", "message": "unknown item id" }
}
```

不可获得（引擎返回 Infinity）——成功 result，`valid=false`：

```json
{
  "item": "mod:creative_only",
  "ready": true,
  "valid": false,
  "score": null,
  "scoreSpecial": "infinity",
  "tier": "UNOBTAINABLE",
  "error": "UNOBTAINABLE"
}
```
