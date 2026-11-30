# Tasks: HTTP 桥接与能力探测

**Input**: Design documents from `/specs/001-http-bridge-capabilities/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: plan/quickstart 要求 JUnit（发现文件、router/auth、capabilities）；端到端靠 quickstart + curl，不强制自动化 E2E。

**Organization**: 按用户故事分阶段，便于增量交付。

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 可并行（不同文件、无未完成依赖）
- **[Story]**: US1 / US2 / US3
- 描述须含确切文件路径

## Phase 1: Setup

**Purpose**: 确认包结构与占位清理

- [x] T001 按 plan 确认并整理目录：`src/main/java/pnnh/mcfusionagent/bridge/`、`bridge/mcp/`、`rpc/`、`compat/`；移除或替换仅占位的 `package-info.java`（保留有用 javadoc 亦可）
- [x] T002 [P] 确认 `src/test/java/pnnh/mcfusionagent/` 测试源码根存在且 `build.gradle` 已有 JUnit（无需新依赖）

---

## Phase 2: Foundational（阻塞所有故事）

**Purpose**: 配置、错误码、RPC 外壳、生命周期骨架——尚不对外监听也可编译

**⚠️ CRITICAL**: 完成前不要开始 US1–US3 的对外行为验收

- [x] T003 实现 `BridgeConfig`（默认 port=25610、bind=127.0.0.1、读系统属性）于 `src/main/java/pnnh/mcfusionagent/bridge/BridgeConfig.java`
- [x] T004 [P] 实现错误码常量于 `src/main/java/pnnh/mcfusionagent/rpc/ErrorCodes.java`
- [x] T005 [P] 实现 RPC 信封类型于 `src/main/java/pnnh/mcfusionagent/rpc/RpcRequest.java` 与 `src/main/java/pnnh/mcfusionagent/rpc/RpcResponse.java`
- [x] T006 实现可注册 method 的 `RpcRouter` 于 `src/main/java/pnnh/mcfusionagent/rpc/RpcRouter.java`
- [x] T007 [P] 实现模组在场探测于 `src/main/java/pnnh/mcfusionagent/compat/ModPresence.java`（jei / complexityanalyzer / mcpfabric）
- [x] T008 实现幂等 `BridgeLifecycle` 骨架（start/stop 状态机、token 生成、尚不绑端口）于 `src/main/java/pnnh/mcfusionagent/bridge/BridgeLifecycle.java`
- [x] T009 在 `src/main/java/pnnh/mcfusionagent/MCFusionAgent.java` 挂接生命周期事件（服务端 starting/stopping + 客户端尽早 start + shutdown 幂等 stop）

**Checkpoint**: 编译通过；生命周期可调用但可暂无真实 HTTP

---

## Phase 3: User Story 1 - 普通 HTTP 健康检查 (Priority: P1) 🎯 MVP

**Goal**: 游戏外 `GET /health` 确认存活；无 Node / 无 MCPFabric

**Independent Test**: `runServer` 后 `curl http://127.0.0.1:25610/health` → `"ok": true`；停服后连接失败

### Tests

- [x] T010 [P] [US1] 为端口占用失败路径写单测或可测钩子说明于 `src/test/java/pnnh/mcfusionagent/bridge/BridgeLifecycleBindTest.java`（能测则测；否则文档化 manual）

### Implementation

- [x] T011 [US1] 实现 `HttpApiServer`：绑 loopback、注册 `GET /health`、优雅 stop于 `src/main/java/pnnh/mcfusionagent/bridge/HttpApiServer.java`
- [x] T012 [US1] 将 `HttpApiServer` 接入 `BridgeLifecycle.start/stop`；端口占用 → ERROR 日志且保持 STOPPED于 `src/main/java/pnnh/mcfusionagent/bridge/BridgeLifecycle.java`
- [x] T013 [US1] 按 [quickstart.md](quickstart.md) A 节验证 health（手动）；必要时修正默认端口/绑定

**Checkpoint**: US1 可独立演示

---

## Phase 4: User Story 2 - 发现文件与鉴权 (Priority: P2)

**Goal**: 写入 `~/.mcfusionagent/bridge.json`；受保护接口校验 Bearer；stop 删文件

**Independent Test**: 启动后文件含 url+token；错 token → 401；停服后文件消失

### Tests

- [x] T014 [P] [US2] 发现文件读写/删除单测于 `src/test/java/pnnh/mcfusionagent/bridge/DiscoveryFileTest.java`
- [x] T015 [P] [US2] Bearer 校验单测于 `src/test/java/pnnh/mcfusionagent/bridge/AuthFilterTest.java`

### Implementation

- [x] T016 [US2] 实现发现文件读写删与可选 POSIX 权限于 `src/main/java/pnnh/mcfusionagent/bridge/DiscoveryFile.java`（契约 [contracts/discovery-file.md](contracts/discovery-file.md)）
- [x] T017 [US2] 实现 `AuthFilter` 于 `src/main/java/pnnh/mcfusionagent/bridge/AuthFilter.java`
- [x] T018 [US2] 在 `HttpApiServer` 增加需鉴权的占位 `POST /rpc`（未知 method 可先返回 METHOD_NOT_FOUND）；lifecycle start 写文件、stop 删文件于 `src/main/java/pnnh/mcfusionagent/bridge/HttpApiServer.java` 与 `BridgeLifecycle.java`
- [x] T019 [US2] 按 quickstart A/C 验证发现文件与 401

**Checkpoint**: US1+US2 可独立验证

---

## Phase 5: User Story 3 - capabilities / fusion_get_status (Priority: P3)

**Goal**: HTTP `fusion.capabilities` 与 MCP `fusion_get_status` 同源；查询组 available=false

**Independent Test**: 带 token 调 `/rpc` 得完整 CapabilityReport；MCP list/call 字段一致

### Tests

- [x] T020 [P] [US3] capabilities 组装单测于 `src/test/java/pnnh/mcfusionagent/rpc/CapabilitiesHandlerTest.java`
- [x] T021 [P] [US3] router 注册 `fusion.capabilities` 单测于 `src/test/java/pnnh/mcfusionagent/rpc/RpcRouterTest.java`

### Implementation

- [x] T022 [US3] 实现 `CapabilitiesHandler`（present 探测 + tools 可用性语义）于 `src/main/java/pnnh/mcfusionagent/rpc/CapabilitiesHandler.java`
- [x] T023 [US3] 将 `fusion.capabilities` 接到 `RpcRouter` 与 `POST /rpc` 于 `src/main/java/pnnh/mcfusionagent/bridge/HttpApiServer.java`
- [x] T024 [US3] 实现最小 MCP HTTP handler（initialize / tools/list / tools/call `fusion_get_status`）于 `src/main/java/pnnh/mcfusionagent/bridge/mcp/McpHttpHandler.java`，挂到同一 HttpServer
- [x] T025 [US3] 按 quickstart A/E 验证 capabilities 与 MCP；更新 `contracts/mcp-status.md` 若传输细节有最终选择（header vs query token）

**Checkpoint**: 三条用户故事均可按契约验收

---

## Phase 6: Polish

- [x] T026 [P] 对照 constitution 自检：无 MCPFabric 依赖、无 Node、无写入 RPC；必要时改 `docs/plan/mcp-fusion-agent.md` 状态句
- [x] T027 跑 `./gradlew test compileJava` 并按 [quickstart.md](quickstart.md) 做一次完整手动验收
- [x] T028 [P] 若实现与契约有出入，回写 `contracts/` 与 `quickstart.md` 保持一致

---

## Dependencies & Execution Order

### Phase Dependencies

- Phase 1 → Phase 2 → US1 (Phase 3) → US2 (Phase 4) → US3 (Phase 5) → Polish
- US2 依赖 US1 的 HttpServer/Lifecycle
- US3 依赖 US2 的鉴权与 `/rpc` 管道

### User Story Dependencies

- **US1**: 仅依赖 Foundational
- **US2**: 依赖 US1 的监听服务器
- **US3**: 依赖 US2 的 token + `/rpc`

### Parallel Opportunities

- T002–T005、T007 可在 Foundational 内并行
- T014/T015、T020/T021 测试可并行编写
- T026/T028 文档可并行

---

## Parallel Example: Foundational

```text
T003 BridgeConfig.java
T004 ErrorCodes.java          } parallel after T001
T005 RpcRequest/Response.java
T007 ModPresence.java
```

---

## Implementation Strategy

### MVP

1. Phase 1–2  
2. Phase 3 (US1 health) → **停下来用 curl 验证**  
3. 再继续 US2 / US3

### Incremental

US1 探活 → US2 发现+鉴权 → US3 capabilities+MCP → Polish

---

## Notes

- 默认不要引入 MCP Java SDK / Tomcat（见 research.md）
- 端口冲突不得静默改绑
- 所有对外 JSON 字段以 contracts 为准
