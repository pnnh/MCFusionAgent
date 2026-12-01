# Implementation Plan: Item Icon Cache

## Architecture

```
GET /iconscache/ns/path.png
  → AuthFilter (Bearer | ?token=)
  → IconService.getOrRender(itemId)
       hit  → IconLruCache.read
       miss → JeiAccess.onClient(ItemIconRenderer.renderPng)
            → IconLruCache.put (LRU evict)
  → image/png bytes

list/get → ItemDtos + iconUrl from BridgeLifecycle.config().baseUrl()
```

## Key types

| Class | Role |
|-------|------|
| `icon.IconPaths` | id ↔ URL path；防穿越 |
| `icon.IconLruCache` | 磁盘缓存 + 张数/字节 LRU |
| `icon.IconCacheSettings` | enabled / maxFiles / maxBytes / sizePx |
| `icon.IconService` | 编排；侧检查 |
| `client.ItemIconRenderer` | 主线程 RenderTarget → NativeImage → PNG |
| `HttpApiServer` | 注册 `/iconscache` |

## Config (`bridge.icons` in client/server toml)

- `enabled` default true（服务端亦可配，但 GET 仍因无 GL 失败）
- `maxFiles` 2000
- `maxBytes` 134217728
- `sizePx` 64
- cache dir: `{gameDir}/mcfusionagent/icon-cache/`（测试可注入 Path）

## Testing

- Unit: `IconPaths`, `IconLruCache` eviction（无 MC）
- Capabilities: `tools.icons` 字段
- ItemDtos: summary 含 iconUrl（注入 baseUrl）
