# Research: HTTP 桥接与能力探测

## 嵌入式 HTTP 实现

- **Decision**: 使用 JDK `com.sun.net.httpserver.HttpServer`，绑定 `127.0.0.1:25610`（可配置）。
- **Rationale**: 零新依赖、体积小、足够支撑 health/rpc/mcp 少量路由；符合「不引入 Node / 不重依赖」定位。
- **Alternatives considered**: Netty（NeoForge 传递依赖里可能有，但 API 面大、生命周期难管）；嵌入式 Jetty/Tomcat（为 MCP SDK Servlet 服务——过重）。

## 端口与配置覆盖

- **Decision**: 默认端口 `25610`、bind `127.0.0.1`。覆盖方式：系统属性 `mcfusionagent.bridge.port` / `mcfusionagent.bridge.bind`（可选后续再加 ModConfig）。占用失败：记 ERROR 日志，**不**写发现文件，**不**静默换端口。
- **Rationale**: 规格边缘情况与 SC；系统属性便于 `runClient -D...` 与 CI。
- **Alternatives considered**: 自动递增端口——违反「静默改绑」禁令；仅配置文件——开发期不如 `-D` 方便。

## 鉴权

- **Decision**: 启动时生成随机 bearer token（UUID 或 32 字节 hex）；`GET /health` **不**要求 token；`POST /rpc` 与 MCP 入口要求 `Authorization: Bearer <token>`。错误/缺失 → HTTP 401 + JSON 错误体。
- **Rationale**: 宪法 Additional Constraints（loopback + bearer）；health 便于探活，受保护接口防同机误用。
- **Alternatives considered**: 全部开放——不安全；health 也鉴权——探活脚本负担略增，可接受但非必须。

## 发现文件

- **Decision**: 路径 `~/.mcfusionagent/bridge.json`（`user.home`）。成功 `start` 后写入；`stop` 时**删除**文件（非改 `alive=false`）。字段见 [contracts/discovery-file.md](contracts/discovery-file.md)。
- **Rationale**: 规格 FR-003/011；删除避免僵尸连接信息。
- **Alternatives considered**: 写 `alive=false`——外部工具易忽略字段；按世界分文件——P1 过早。

## 生命周期（何时起停）

- **Decision**:
  - **专用服务端 / 集成服务端**：`ServerStartingEvent` 启动，`ServerStoppingEvent` 停止。
  - **物理客户端**：在客户端 setup 完成后尽早启动（模组加载后即可探活）；游戏进程退出时停止（JVM shutdown hook + 客户端停止事件双保险）。
  - 单人世界：集成服务端事件会再走一遍；`BridgeLifecycle` MUST 幂等（已启动则跳过，已停止则跳过）。
- **Rationale**: 规格：服务端启动后可访问；客户端尽早可访问；避免双启端口冲突。
- **Alternatives considered**: 仅进世界后启动——主菜单无法探活，削弱 SC-001；仅服务端事件——纯客户端无逻辑服务器时可能漏启（仍以客户端启动为准）。

## JSON-RPC 形态（普通 HTTP）

- **Decision**: `POST /rpc`，body：`{"method":"fusion.capabilities","params":{},"id":1}`；响应：`{"id", "result"| "error"}`。另提供 `GET /health`。
- **Rationale**: 与计划文档 `fusion.*` 命名一致；脚本友好；后续方法挂同一 router。
- **Alternatives considered**: 纯 REST `/v1/capabilities`——可并存于远期；P1 先统一 RPC 减少面。

## MCP 同进程最小实现

- **Decision**: **不**引入官方 MCP Java SDK / Servlet 容器。在同一 HttpServer 上挂 `/mcp`（或 `/mcp/message` 视最终选定传输），实现足以让支持 HTTP MCP 的客户端完成：initialize → tools/list → tools/call(`fusion_get_status`)。若某传输细节在实现中阻塞，优先保证 HTTP `/rpc` 完整，MCP 以「可被 curl 模拟的 JSON-RPC 会话」验收，并在 quickstart 写明。
- **Rationale**: FR-006 MUST 至少一条完整路径（HTTP），SHOULD MCP；SDK+Tomcat 与模组体积/类加载冲突风险高。
- **Alternatives considered**: 官方 SDK + embed Tomcat——过重；伴生 Node——已被否决；完全推迟 MCP——削弱 P1「打通」叙事，故保留最小自研层。

## 能力探测字段与「可用」语义

- **Decision**: `present` = `ModList.get().isLoaded(modId)`；本 feature 中 `items`/`recipes`/`cost` 的 `available` **恒为 false**（查询未实现），即使 JEI/CA present=true。`status`/`bridge` available=true。错误码常量预留 `JEI_UNAVAILABLE`、`CA_UNAVAILABLE`、`NOT_IMPLEMENTED`。
- **Rationale**: 规格假设与 FR-008；避免「在场」被误读为「可查」。
- **Alternatives considered**: present 则 available=true——会让客户端空调用后才失败，较差。

## 线程模型

- **Decision**: HttpServer 默认 executor 处理请求；`CapabilitiesHandler` 只读 `ModList` / 静态配置，不访问 Level/Player。禁止在 HTTP 线程调用需主线程的游戏 API（本 feature 无此类调用）。
- **Rationale**: 宪法 V、FR-010。
- **Alternatives considered**: 每个请求 `server.execute()` 回主线程——本 feature 无必要，徒增延迟。
