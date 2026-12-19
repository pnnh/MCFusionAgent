# HTTP / MCP 配置与连接指南

MCFusionAgent 在游戏进程内监听 **本机回环**，同时提供普通 HTTP 与 MCP-over-HTTP。不需要伴生 Node，也不依赖 MCPFabric。

## 环境与默认端口

| 进程 | 配置文件 | 默认端口 |
|------|----------|----------|
| 客户端 / 单人整合服（同一 JVM） | `config/mcfusionagent-client.toml` | **25610** |
| 专用服务端进程 | `config/mcfusionagent-server.toml` | **25611** |

同机「专用服 + 另开客户端」时两端各听各的，避免冲突。单人只听客户端端口。

## 配置项（`bridge` 段）

首次运行后在 `config/` 生成带注释的 toml。常用键：

| 键 | 默认 | 说明 |
|----|------|------|
| `enabled` | `true` | `false` 则不监听 |
| `port` | 见上表 | 1–65535；勿与 MCPFabric（常见 25599）冲突 |
| `bind` | `127.0.0.1` | 仅允许 loopback（`127.0.0.1` / `localhost` / `::1`） |
| `writeDiscoveryFile` | `false` | 可选写发现 JSON；默认关 |
| `discoveryFile` | 侧分路径 | 如 `~/.mcfusionagent/bridge-client.json` |
| `authToken` | 空 | 空=每次启动随机并在 `latest.log` INFO 打印；建议脚本写入固定值 |
| `icons.enabled` | `true` | 懒生成物品 PNG（`GET /iconscache/...`）并在 list/get 填 `iconUrl` |
| `icons.maxFiles` | `2000` | 缓存文件数上限（LRU） |
| `icons.maxBytes` | `134217728` | 缓存总字节上限（默认 128 MiB） |
| `icons.sizePx` | `64` | 渲染边长（16–256） |

紧急覆盖（测试）：`-Dmcfusionagent.bridge.port=...` / `-Dmcfusionagent.bridge.bind=...`。

## 鉴权

受保护路径：`POST /rpc`、`POST /mcp`、`GET /iconscache/...`。  
Header：`Authorization: Bearer <token>`；`/mcp` 与 `/iconscache` 另支持 `?token=`（便于 `<img src>`）。

`GET /health` **不需要** token。

## 端点

设 `BASE=http://127.0.0.1:25610`（服务端改 25611）。

| 方法 | 路径 | 作用 |
|------|------|------|
| GET | `/health` | 存活 |
| POST | `/rpc` | JSON：`{ "method", "params", "id" }` |
| POST | `/mcp` | MCP：`initialize` / `tools/list` / `tools/call` / `ping` |
| GET | `/iconscache/{namespace}/{path}.png` | 物品图标 PNG（懒缓存；需**客户端**桥） |

`fusion.items.list` / `get` 在图标启用时返回 `iconUrl`，例如  
`http://127.0.0.1:25610/iconscache/minecraft/diamond.png`。  
首次 GET 在主线程渲染并写入 `{gameDir}/mcfusionagent/icon-cache/`；之后读盘。专用服进程无 GL，`tools.icons.available=false`。

### RPC 方法（节选）

| method | 说明 |
|--------|------|
| `fusion.capabilities` | 能力矩阵（含 `tools.icons`） |
| `fusion.cost.status` / `fusion.cost.get` | CA 成本（需 CA） |
| `fusion.items.list` / `fusion.items.get` | 原生物品注册表（客户端 25610 与专用服 25611；可含 `iconUrl`） |
| `fusion.recipes.listForResult` / `fusion.recipes.get` | 原生产出配方（`RecipeManager`；不要求 JEI） |
| `fusion.jei.status` / `fusion.jei.recipes.listForResult` | 可选 JEI 增强（仅客户端 Runtime 就绪） |

未进世界或配方尚未同步时，配方查询返回 `RECIPES_NOT_READY`，而不是空列表。

### MCP 工具名

`fusion_get_status`、`fusion_cost_status`、`fusion_get_cost`、`fusion_list_items`、`fusion_get_item`、`fusion_list_recipes_for`、`fusion_get_recipe`、`fusion_jei_status`、`fusion_jei_list_recipes_for`。

## 最小示例

```bash
TOKEN='你的令牌'
BASE=http://127.0.0.1:25610

curl -sS "$BASE/health"

curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.capabilities","params":{},"id":1}' \
  "$BASE/rpc"

curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"jsonrpc":"2.0","id":1,"method":"tools/list"}' \
  "$BASE/mcp"
```

`/mcp` 使用 HTTP chunked 响应。若 MCP 客户端报 chunk 解析错误，检查杀毒软件 Web Shield 是否改写了本机 `/mcp`；可将 `127.0.0.1` 加入排除后重试。

## 绑定失败

端口占用或权限不足时：**游戏照常启动**，`latest.log` 有 ERROR，进游戏后聊天区有一条提醒。请改 toml 端口或释放占用。

## 发现文件（可选）

默认不写。开启 `writeDiscoveryFile` 后，文件含 `url`、`token` 等；停服时删除本进程写过的文件。同机双端请用不同 `discoveryFile`。详见 [specs/001 …/discovery-file.md](../specs/001-http-bridge-capabilities/contracts/discovery-file.md)。

## 相关

- 错误码：[error-codes.md](./error-codes.md)
- 功能 quickstart：`specs/001` / `002` / `006` / `007` / `008`
