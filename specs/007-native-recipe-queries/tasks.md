# Tasks: 原生产出配方查询

**Input**: `/specs/007-native-recipe-queries/`

## Phase 1: Setup

- [x] T001 将当前 feature 记为 `specs/007-native-recipe-queries`

## Phase 2: Foundational

- [x] T002 在 `ErrorCodes.java` 增加 `RECIPES_NOT_READY`，并在 `HttpApiServer.java` 映射 503
- [x] T003 实现 `src/main/java/pnnh/mcfusionagent/query/RecipeIndex.java` 产出索引与失效

## Phase 3: User Story 1 (P1)

- [x] T004 [US1] 实现 `NativeRecipeQueries.java` 的 listForResult，未就绪返回 `RECIPES_NOT_READY`
- [x] T005 [US1] `RecipeHandlers.java` 切到原生 list
- [x] T006 [US1] 在 `MCFusionAgent.java` 监听配方重载/同步并失效索引

## Phase 4: User Story 2 (P2)

- [x] T007 [US2] 实现 get：只读展开 Ingredient，输出 inputs/outputs
- [x] T008 [US2] `RecipeHandlers.java` 切到原生 get

## Phase 5: User Story 3 (P3)

- [x] T009 [US3] `CapabilitiesHandler.java` 的 recipes 改为原生就绪
- [x] T010 [US3] 更新 `CapabilitiesHandlerTest.java` 与 MCP 配方描述

## Phase 6: Polish

- [x] T011 更新 docs 错误码与指南、version
- [x] T012 `.\gradlew.bat test`

## Dependencies

006 的 GameThreads 与物品 id 校验完成后开始。
