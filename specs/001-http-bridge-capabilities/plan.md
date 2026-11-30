# Implementation Plan: HTTP 桥接与能力探测

**Branch**: `001-http-bridge-capabilities` | **Date**: 2026-11-30 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-http-bridge-capabilities/spec.md`

## Summary

在模组进程内用 JDK 嵌入式 HTTP 监听本机回环：客户端默认 **25610**、专用服务端默认 **25611**（NeoForge toml 可改）。提供 `GET /health`、带 bearer 的 `POST /rpc`（`fusion.capabilities`）。发现文件默认关闭；开启后写入侧分路径并在停服时删除。绑定失败不阻止游戏，记 ERROR + 进服聊天提醒。同进程 MCP HTTP 暴露 status 等工具。不引入 Node、不依赖 MCPFabric。

## Technical Context

**Language/Version**: Java 21，Minecraft 1.21.1，NeoForge 21.1.251

**Primary Dependencies**: NeoForge 生命周期事件；JDK `com.sun.net.httpserver.HttpServer`；JSON 用游戏已有 Gson（或等价）。本 feature **不**引入 MCP Java SDK / 嵌入式 Tomcat（见 [research.md](research.md)）。

**Storage**: 可选发现文件（默认关；侧分 `bridge-client.json` / `bridge-server.json`）；鉴权 token 来自 toml 或会话随机（INFO 打日志）。

**Testing**: JUnit 测 router/auth/capabilities 组装与发现文件序列化；端到端按 [quickstart.md](quickstart.md) 用 `runClient`/`runServer` + `curl`。

**Target Platform**: 本机 loopback；专用服务端与集成客户端（单人）均需能起桥接。

**Project Type**: 单模块 NeoForge 模组

**Performance Goals**: 健康检查与 capabilities 在 HTTP 线程完成模组列表探测；不得阻塞服务端 tick；连续探测游戏仍可操作（SC-005）。

**Constraints**: 默认只绑 `127.0.0.1`；端口占用失败可见、不阻断游戏、可选发现文件；无 Node；无 MCPFabric API；无写入类 RPC。

**Scale/Scope**: health + discovery + capabilities/status（HTTP 必达，MCP status SHOULD）；后续查询 RPC 仅预留 router 扩展点。

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 原则 | 结果 |
| --- | --- |
| I. Independent Mod | 通过。零 MCPFabric 依赖；单独安装可起桥接。 |
| II. Dual External Interface | 通过。HTTP 一等；同进程 MCP 最小入口；无强制 Node。 |
| III. Query-First Scope | 通过。仅 status/health；无写入、无 JEI/CA 查询实现。 |
| IV. Safe Optional Integration | 通过。JEI/CA/MCPFabric 仅 `ModList` 探测；查询组 `available=false` + 错误码提示。 |
| V. Game-Thread Safety | 通过。HttpServer 工作线程处理；本 feature 不碰世界状态。 |
| VI. Spec-Driven / AGPL | 通过。本目录为权威规格；不打包第三方模组。 |

Phase 1 之后复检：仍通过。无 Complexity Tracking 例外。

## Project Structure

### Documentation (this feature)

```text
specs/001-http-bridge-capabilities/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── http-api.md
│   ├── discovery-file.md
│   └── mcp-status.md
├── checklists/
│   └── requirements.md
└── tasks.md                 # /speckit-tasks 生成
```

### Source Code (repository root)

```text
src/main/java/pnnh/mcfusionagent/
├── MCFusionAgent.java              # 注册桥接生命周期
├── bridge/
│   ├── BridgeConfig.java           # 端口/bind（系统属性可覆盖）
│   ├── BridgeLifecycle.java        # start/stop、token、发现文件
│   ├── HttpApiServer.java          # JDK HttpServer 路由
│   ├── AuthFilter.java             # Bearer 校验
│   ├── DiscoveryFile.java          # ~/.mcfusionagent/bridge.json
│   └── mcp/
│       └── McpHttpHandler.java     # 最小 MCP HTTP（tools/list|call）
├── rpc/
│   ├── RpcRouter.java
│   ├── RpcRequest.java / RpcResponse.java
│   ├── ErrorCodes.java
│   └── CapabilitiesHandler.java    # fusion.capabilities
├── compat/                         # 本 feature 仅探测，不 import 第三方 API
│   └── ModPresence.java            # jei / complexityanalyzer / mcpfabric
└── query/                          # 占位，本 feature 不实现查询 DTO 逻辑

src/test/java/pnnh/mcfusionagent/
├── bridge/DiscoveryFileTest.java
├── rpc/CapabilitiesHandlerTest.java
└── rpc/AuthAndRouterTest.java
```

**Structure Decision**: 沿用仓库已有 `bridge/` `rpc/` `compat/` 包；HTTP 与 MCP 共用 `RpcRouter` / `CapabilitiesHandler`。

## Complexity Tracking

无。
