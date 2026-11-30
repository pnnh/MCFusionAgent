# Tasks: JEI 物品与产出配方

- [x] T001 实现 `JeiAccess` + `FusionJeiPlugin` 于 `compat/jei/`
- [x] T002 实现物品 DTO/过滤分页于 `query/ItemDtos.java`（纯分页助手 `ItemPaging`）
- [x] T003 实现 `ItemHandlers` list/get 并注册 RPC+MCP（经 `JeiFacade` 反射，无硬 JEI 依赖）
- [x] T004 实现 `RecipeHandlers` listForResult/get 并注册 RPC+MCP
- [x] T005 更新 `CapabilitiesHandler` items/recipes 可用性
- [x] T006 扩展 `ErrorCodes`（`JEI_NOT_READY`/`RECIPE_NOT_FOUND`）
- [x] T007 分页过滤单测 + `./gradlew test`
- [x] T008 文档状态更新；`runClient -PquickPlayWorld="New World"` 抽测通过
