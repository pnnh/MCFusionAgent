# Tasks: Complexity Analyzer 成本查询

**Input**: Design documents from `/specs/002-ca-cost-query/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, 001 已实现

## Phase 1: Setup

- [x] T001 在 `build.gradle` 增加 CA `compileOnly` + `localRuntime`（`maven.modrinth:complexity-analyzer:0.9.6-alpha-1.21.1`），可用 `-PnoCa` 关掉运行时
- [x] T002 [P] 确认 `neoforge.mods.toml` 中 `complexityanalyzer` optional AFTER 已存在

## Phase 2: Foundational

- [x] T003 实现 `ComplexityAccess` 门面于 `src/main/java/pnnh/mcfusionagent/compat/complexity/ComplexityAccess.java`
- [x] T004 [P] 实现 `CostDto` JSON 组装（含 Infinity 处理）于 `src/main/java/pnnh/mcfusionagent/query/CostDto.java`
- [x] T005 扩展 `ErrorCodes`：`CA_NOT_READY` / `ITEM_NOT_FOUND` / `UNCALCULABLE` / `UNOBTAINABLE` 于 `src/main/java/pnnh/mcfusionagent/rpc/ErrorCodes.java`

## Phase 3: User Story 1 - get cost (P1) 🎯

- [x] T006 [P] [US1] CostDto / 哨兵值单测于 `src/test/java/pnnh/mcfusionagent/query/CostDtoTest.java`
- [x] T007 [US1] 实现 `CostHandlers.get` 于 `src/main/java/pnnh/mcfusionagent/rpc/CostHandlers.java`
- [x] T008 [US1] 注册 `fusion.cost.get` 到 `BridgeLifecycle` / router
- [x] T009 [US1] MCP `tools/list`+`call` 增加 `fusion_get_cost` 于 `McpHttpHandler.java`

## Phase 4: User Story 2 - status (P2)

- [x] T010 [US2] 实现 `CostHandlers.status` 并注册 `fusion.cost.status` + MCP `fusion_cost_status`
- [x] T011 [P] [US2] 无 CA / 未就绪分支单测（门面可注入或静态假）于 `src/test/java/pnnh/mcfusionagent/rpc/CostHandlersTest.java`

## Phase 5: User Story 3 - capabilities (P3)

- [x] T012 [US3] 更新 `CapabilitiesHandler`：`tools.cost` 依 present+ready
- [x] T013 [US3] 更新 capabilities 相关单测于 `CapabilitiesHandlerTest.java`

## Phase 6: Polish

- [x] T014 跑 `./gradlew test compileJava`；按 quickstart 在有 CA 的 `runServer` 上抽测（若时间允许）
- [x] T015 [P] 更新 `docs/plan/mcp-fusion-agent.md` 状态；标记 spec Implemented

## Dependencies

Setup → Foundational → US1 → US2 → US3 → Polish

## MVP

T001–T009（单物品 get）即可演示核心价值。
