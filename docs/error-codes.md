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
| `JEI_UNAVAILABLE` | JEI / 客户端渲染不可用 | 未装 JEI；专用服务端；图标 GET 打到无 GL 的进程 | 客户端安装 JEI；图标与 JEI 查询用客户端桥（25610） |
| `JEI_NOT_READY` | JEI / 客户端未就绪 | Runtime 未就绪；Minecraft 实例尚未可用 | 进入世界后再查 |
| `ITEM_NOT_FOUND` | 物品不存在 | 非法 registry id；不在 JEI 索引；非法 icon 路径 | 核对 `namespace:path` |
| `RECIPE_NOT_FOUND` | 配方不存在 | `recipeId` 与 list 结果不一致 | 先 `recipes.listForResult` 再 get |
| `CA_UNAVAILABLE` | Complexity Analyzer 未安装/不可用 | 未装 CA 或 API 不可达 | 安装 CA，或忽略成本接口 |
| `CA_NOT_READY` | CA 分析未完成 | 进世界后仍在计算 | 轮询 `fusion.cost.status` 至 `ready=true` |
| `UNCALCULABLE` | 成本不可计算 | CA 返回 NaN 等 | 换物品或视业务跳过 |
| `UNOBTAINABLE` | 成本视为不可获得 | CA 返回 Infinity | 视业务标记为无法获取 |
| `NOT_IMPLEMENTED` | 能力未实现/已关闭 | 如 `bridge.icons.enabled=false` | 打开配置或改用其它接口 |
| `INTERNAL` | 内部错误 | 超时、中断、渲染失败 | 查 `latest.log`；重试 |

## 与 capabilities 的关系

`fusion.capabilities` / `fusion_get_status` 的 `tools.items|recipes|cost|icons.error` 使用上表同一批码（如 `JEI_UNAVAILABLE`、`CA_NOT_READY`），表示**工具组当前不可用原因**，不一定伴随一次失败的 RPC 调用。

## HTTP 状态码（补充）

| HTTP | 何时 |
|------|------|
| 200 | RPC 业务成功，或业务错误包在 JSON `error` 中（视实现；本模组 RPC 业务错误多为 200 + `error` 对象）；图标 PNG 成功 |
| 401 | Bearer / `?token=` 无效 → 常配合 `UNAUTHORIZED` |
| 400 | 请求体无法解析等 |
| 404 | 图标路径非法或未知物品 |
| 503 | 图标在专用服/未启用等（`JEI_UNAVAILABLE` / `NOT_IMPLEMENTED`） |

MCP：鉴权失败时工具层可能返回 JSON-RPC 错误；业务错误常在 `tools/call` 结果中 `isError: true` 并带 `code`。
