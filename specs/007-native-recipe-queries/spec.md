# Feature Specification: 原生产出配方查询

**Feature Branch**: `007-native-recipe-queries`

**Created**: 2026-12-19

**Status**: Implemented

**Input**: User description: "25610/25611 在无 JEI 时按 RecipeManager 查询物品作为产出的配方；配方 id 稳定；未就绪不得空成功；重载后索引失效重建。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 按产出物品列出配方 (Priority: P1)

外部工具在客户端或专用服务端，按物品 id 列出将该物品作为产出的配方。不要求 JEI。每条含稳定配方 id、原生配方类型 id 与标题。

**Why this priority**: 专用服务端配方查询是补齐能力的核心。

**Independent Test**: 无 JEI 的专用服务端就绪后，对 `minecraft:crafting_table` 调用 `fusion.recipes.listForResult` 得到非空列表。

**Acceptance Scenarios**:

1. **Given** 配方数据已加载且无 JEI，**When** listForResult，**Then** 返回 recipes 数组与 total。
2. **Given** 物品存在但没有任何以它为产出的原生配方，**When** listForResult，**Then** 成功返回空列表。
3. **Given** 未知物品，**When** listForResult，**Then** `ITEM_NOT_FOUND`。
4. **Given** 配方尚未同步或尚未加载，**When** listForResult，**Then** 返回未就绪错误，而不是空成功。

---

### User Story 2 - 配方详情 (Priority: P2)

外部工具用产出物品与配方 id 获取输入/输出物品 id。标签原料展开为当前标签下的物品 id，且不修改游戏内物品堆栈。

**Why this priority**: 列表只给索引，详情才可用于工具分析。

**Independent Test**: 先 list 再 get，详情含 inputs 与 outputs。

**Acceptance Scenarios**:

1. **Given** list 返回的 recipeId，**When** get，**Then** 返回 id、item、categoryId、categoryTitle、inputs、outputs。
2. **Given** 不存在的 recipeId，**When** get，**Then** `RECIPE_NOT_FOUND`。
3. **Given** 配方重载，**When** 再次查询，**Then** 结果反映新配方数据。

---

### User Story 3 - 能力探测 (Priority: P3)

capabilities 的 `tools.recipes` 取决于原生配方数据是否就绪，不再取决于 JEI。

**Acceptance Scenarios**:

1. **Given** 专用服务端配方已加载且无 JEI，**When** capabilities，**Then** `tools.recipes.available=true`。
2. **Given** 客户端尚未进世界，**When** capabilities，**Then** recipes 不可用并给出未就绪原因。

---

### Edge Cases

- 特殊配方产出为空：不纳入产出索引。
- 仅存在于 JEI 插件、没有进入 RecipeManager 的配方：本切片不出现。
- 客户端与专用服务端短暂数据不一致：各自以本进程已加载配方为准。
- 大规模整合包：按产出物品建立索引，避免每次全表扫描。
- 专用服务端安装了 JEI：仍以 RecipeManager 为准。

## Requirements *(mandatory)*

- **FR-001**: `fusion.recipes.listForResult` / `get` MUST 以当前进程已加载的原生配方为默认数据源。
- **FR-002**: 配方查询 MUST NOT 要求 JEI。
- **FR-003**: 配方 id MUST 使用稳定的原生配方标识；categoryId MUST 使用原生配方类型 id。
- **FR-004**: 仅索引「结果物品非空」的配方；list 以产出物品匹配。
- **FR-005**: 配方未就绪 MUST 返回未就绪错误。
- **FR-006**: 数据包或配方同步重载后 MUST 使索引失效并在后续查询时重建。
- **FR-007**: 读取原料时 MUST NOT 修改游戏物品堆栈。
- **FR-008**: `tools.recipes` MUST 取决于原生配方就绪，MUST NOT 取决于 JEI。
- **FR-009**: HTTP/MCP 同源；MCP 描述 MUST 不再声称配方来自 JEI。
- **FR-010**: 查询 MUST 在游戏线程访问配方数据。

### Key Entities

- **RecipeSummary**: id、categoryId、categoryTitle
- **RecipeDetail**: 另含 item、inputs、outputs
- **RecipeIndex**: 产出物品到配方列表的映射

## Success Criteria *(mandatory)*

- **SC-001**: 无 JEI 专用服务端就绪后，可列出并读取至少一条原版工作台类产出配方。
- **SC-002**: 未进世界的客户端配方查询 100% 被识别为未就绪，而不是空成功。
- **SC-003**: 重载后再次查询能看到更新后的配方集合。

## Assumptions

- 依赖 006 的物品存在性判断与游戏线程调度。
- JEI 独有分类留给 008，不进入默认配方列表。
- 本切片不做原料反查。
