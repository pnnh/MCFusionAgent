# 错误码表

HTTP `/rpc` 与 MCP `tools/call` 使用同一套字符串错误码（JSON 字段 `error.code`，或 MCP 工具结果里的 `code`）。  
权威源码：`pnnh.mcfusionagent.rpc.ErrorCodes`。

## 一览

| 码 | 含义 | 典型场景 | 建议处理 |
|----|------|----------|----------|
| `UNAUTHORIZED` | 鉴权失败 | 缺少/错误 Bearer token | 检查 `bridge.authToken` 或 `latest.log` 中的会话 token |
| `INVALID_REQUEST` | 请求不合法 | 缺 `params.item`、JSON 无法解析等 | 按接口契约补全参数 |
| `METHOD_NOT_FOUND` | 未知方法/工具 | 拼错 `fusion.*` 或 MCP tool 名 | 对照 capabilities / `tools/list` |
| `NOT_IMPLEMENTED` | 能力未实现 | 预留；当前主路径较少使用 | 升级模组或改用已实现接口 |
| `GAME_NOT_READY` | 游戏数据未就绪 | 游戏实例不可调度；物品标签尚未绑定 | 进入世界或等待服务端完成加载后再查 |
| `RECIPES_NOT_READY` | 配方未就绪 | 专用服配方尚未加载；客户端尚未同步配方 | 进入世界或等待服务端启动完成后再查 |
| `JEI_UNAVAILABLE` | JEI 增强不可用 | 未装 JEI；专用服务端无 JEI Runtime | 仅在需要 JEI 增强时于客户端安装 JEI；默认物品/配方查询不需要 JEI |
| `JEI_NOT_READY` | JEI Runtime 未就绪 | 已装 JEI 但客户端 Runtime 尚未可用 | 进入世界后再请求 JEI 增强 |
| `CLIENT_RENDER_UNAVAILABLE` | 客户端渲染不可用 | 图标 GET 打到专用服务端或其它无 GL 进程 | 改用客户端桥（25610） |
| `ITEM_NOT_FOUND` | 物品不存在 | 非法 registry id；非法 icon 路径 | 核对 `namespace:path` |
| `RECIPE_NOT_FOUND` | 配方不存在 | `recipeId` 与 list 结果不一致 | 先 `recipes.listForResult` 再 get |
| `CA_UNAVAILABLE` | Complexity Analyzer 未安装/不可用 | 未装 CA 或 API 不可达 | 安装 CA，或忽略成本接口 |
| `CA_NOT_READY` | CA 分析未完成 | 进世界后仍在计算 | 轮询 `fusion.cost.status` 至 `ready=true` |
| `UNCALCULABLE` | 成本不可计算 | CA 返回 NaN 等 | 换物品或视业务跳过 |
| `UNOBTAINABLE` | 成本视为不可获得 | CA 返回 Infinity | 视业务标记为无法获取 |
| `NOT_IMPLEMENTED` | 能力未实现/已关闭 | 如 `bridge.icons.enabled=false` | 打开配置或改用其它接口 |
| `INTERNAL` | 内部错误 | 超时、中断、渲染失败 | 查 `latest.log`；重试 |

## 与 capabilities 的关系

`fusion.capabilities` / `fusion_get_status` 的 `tools.items|recipes|jei|cost|icons.error` 使用上表同一批码，表示**工具组当前不可用原因**，不一定伴随一次失败的 RPC 调用。  
`tools.items` / `tools.recipes` 反映原生数据是否就绪，不取决于 JEI。`tools.jei` 才表示 JEI 增强。

## HTTP 状态码（补充）

| HTTP | 何时 |
|------|------|
| 200 | RPC 业务成功，或业务错误包在 JSON `error` 中（视实现；本模组 RPC 业务错误多为 200 + `error` 对象）；图标 PNG 成功 |
| 401 | Bearer / `?token=` 无效 → 常配合 `UNAUTHORIZED` |
| 400 | 请求体无法解析等 |
| 404 | 图标路径非法或未知物品 |
| 503 | 图标在专用服/未启用，或游戏/配方未就绪等（`CLIENT_RENDER_UNAVAILABLE` / `NOT_IMPLEMENTED` / `GAME_NOT_READY` / `RECIPES_NOT_READY`） |

MCP：鉴权失败时工具层可能返回 JSON-RPC 错误；业务错误常在 `tools/call` 结果中 `isError: true` 并带 `code`。
