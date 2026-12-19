# Tasks: JEI 可选增强

## Phase 1: Setup

- [x] T001 将当前 feature 记为 `specs/008-jei-optional-enhance`

## Phase 2: Foundational

- [x] T002 确认 `ItemHandlers`/`RecipeHandlers` 不再默认调用 `JeiFacade`

## Phase 3: User Story 1 (P1)

- [x] T003 [US1] 保持原生查询主路径不写入 JEI 字段

## Phase 4: User Story 2 (P2)

- [x] T004 [US2] 新增 `src/main/java/pnnh/mcfusionagent/rpc/JeiEnhanceHandlers.java`
- [x] T005 [US2] 在 `BridgeLifecycle.java` 与 `McpHttpHandler.java` 注册增强方法
- [x] T006 [US2] 调整 `JeiAccess.java`：专用服务端增强返回 `JEI_UNAVAILABLE`

## Phase 5: User Story 3 (P3)

- [x] T007 [US3] `CapabilitiesHandler.java` 增加 `tools.jei`
- [x] T008 [US3] 更新 `CapabilitiesHandlerTest.java`

## Phase 6: Polish

- [x] T009 更新 docs 与 version
- [x] T010 `.\gradlew.bat test`
