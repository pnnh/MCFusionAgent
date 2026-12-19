# Tasks: 原生物品查询

**Input**: Design documents from `/specs/006-native-item-queries/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

## Phase 1: Setup

- [x] T001 确认 006 为当前 feature，并记录与 003 物品门闩的差异于 `specs/006-native-item-queries/spec.md`

## Phase 2: Foundational

- [x] T002 在 `src/main/java/pnnh/mcfusionagent/rpc/ErrorCodes.java` 增加 `GAME_NOT_READY`、`CLIENT_RENDER_UNAVAILABLE`
- [x] T003 实现双端游戏线程调度 `src/main/java/pnnh/mcfusionagent/query/GameThreads.java`，并在 `MCFusionAgent.java` 绑定/清理服务端实例
- [x] T004 更新 `src/main/java/pnnh/mcfusionagent/bridge/HttpApiServer.java`，将新错误码映射为 503

## Phase 3: User Story 1 - 无 JEI 分页列出物品 (P1)

**Goal**: 客户端与专用服务端均可按注册表分页列出物品  
**Independent Test**: 无 JEI 时 `fusion.items.list` 返回分页

- [x] T005 [US1] 实现 `src/main/java/pnnh/mcfusionagent/query/NativeItemQueries.java` 的 list（过滤、分页、跳过空堆栈）
- [x] T006 [US1] 将 `src/main/java/pnnh/mcfusionagent/rpc/ItemHandlers.java` 的 list 切到原生查询
- [x] T007 [US1] 更新 MCP 物品列表描述于 `src/main/java/pnnh/mcfusionagent/bridge/mcp/McpHttpHandler.java`

## Phase 4: User Story 2 - 单物品详情含 tags (P2)

**Goal**: 按 registry id 返回详情；标签未就绪则未就绪错误  
**Independent Test**: `fusion.items.get` 返回 tags

- [x] T008 [US2] 在 `NativeItemQueries.java` 实现 get，标签未绑定返回 `GAME_NOT_READY`
- [x] T009 [US2] 将 `ItemHandlers.java` 的 get 切到原生查询
- [x] T010 [US2] 更新 MCP 物品详情描述于 `McpHttpHandler.java`

## Phase 5: User Story 3 - 能力探测与图标错误语义 (P3)

**Goal**: items 可用性跟原生就绪走；图标不再借用 JEI 错误码  
**Independent Test**: 无 JEI 时 capabilities.items 可用；专用服图标返回新码

- [x] T011 [US3] 更新 `src/main/java/pnnh/mcfusionagent/rpc/CapabilitiesHandler.java`，items 取决于原生就绪
- [x] T012 [US3] 更新 `src/main/java/pnnh/mcfusionagent/icon/IconService.java`：注册表解析堆栈；专用服用 `CLIENT_RENDER_UNAVAILABLE`；客户端调度改走 `GameThreads`
- [x] T013 [US3] 更新 `src/test/java/pnnh/mcfusionagent/rpc/CapabilitiesHandlerTest.java`

## Phase 6: Polish

- [x] T014 更新 `docs/error-codes.md`、`docs/http-mcp-guide.md`、`docs/version.md`、`README.md`
- [x] T015 运行 `.\gradlew.bat test`

## Dependencies

- Setup → Foundational → US1 → US2 → US3 → Polish
- US2 依赖 US1 的 NativeItemQueries
- US3 依赖新错误码

## Implementation Strategy

MVP 为 US1；本会话继续完成 US2/US3。
