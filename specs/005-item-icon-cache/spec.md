# Feature Specification: Item Icon Cache (005)

**Feature Branch**: `005-item-icon-cache`  
**Status**: Active  
**Depends on**: 001 HTTP bridge, 003 JEI items (list/get consumers)

## User Story

作为外部工具（编辑器 / MCP / 脚本）开发者，我希望 `fusion.items.list` / `get` 返回可拉取的物品图标 URL，并在首次访问该 URL 时由桥接懒生成 PNG，以便在 UI 中展示物品图标且不预热全量缓存。

## Requirements

- **FR-001**: `list` / `get` 每条物品包含 `iconUrl`（绝对 URL：`{baseUrl}/iconscache/{namespace}/{path}.png`）。
- **FR-002**: `GET /iconscache/{namespace}/{path}.png` 返回 `image/png`；支持 Bearer 或 `?token=` 鉴权（与 MCP 一致）。
- **FR-003**: 缓存未命中时在**客户端主线程**用物品渲染器生成 PNG 并写入磁盘缓存；命中则直接读盘。
- **FR-004**: 不预热全量图标；仅在 GET 时生成。
- **FR-005**: LRU 限制：默认最多 **2000** 张且总大小约 **128 MiB**（toml 可配）。
- **FR-006**: `fusion.capabilities.tools.icons`：客户端桥可用时 `available=true`；专用服 `available=false` + `CLIENT_RENDER_UNAVAILABLE`（图标需客户端 GL；006 起不再借用 `JEI_UNAVAILABLE`）。
- **FR-007**: 一期按 registry id（忽略 NBT 变体）；路径禁止 `..` 穿越。
- **FR-008**: 绑定失败 / 图标关闭时不阻塞游戏；禁用时 list/get 可不返回 `iconUrl` 或返回但 GET 503。

## Success Criteria

- 客户端进世界后，list 含 `iconUrl`；curl 带 token GET 该 URL 得到 PNG。
- 第二次 GET 不经主线程渲染（缓存命中）。
- 超过 maxFiles/maxBytes 后旧文件被驱逐。
- 专用服 capabilities 中 icons 不可用。

## Out of Scope

- 流体 / 化学品图标、NBT 变体指纹、JEI 内部纹理反射、远程非 loopback 访问。
