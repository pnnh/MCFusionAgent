# Feature Specification: JEI 物品与产出配方查询

**Feature Branch**: `003-jei-items-recipes`

**Created**: 2026-11-30

**Status**: Implemented（默认物品/配方数据源已由 006/007 改为原生；JEI 增强见 008）

**Input**: User description: "依据 docs/plan 的 P3：经 HTTP/MCP 暴露 JEI 物品分页列表、单物品详情（含 tags）、物品作为产出的配方列表/详情。无 JEI/无 Runtime 返回错误码。不做原料反查、流体、GUI 坐标。依赖 001 桥接。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 分页列出物品 (Priority: P1)

在已加载 JEI Runtime 的客户端（单人/带 JEI 的客户端）上，外部工具分页列出物品，可按关键词、namespace、tag 过滤；列表项含 id、displayName、modId，不含全量 tags。

**Why this priority**: 物品枚举是配方/详情的入口。

**Independent Test**: `runClient` 进世界后调 `fusion.items.list`，得到非空分页；无 JEI 时 `JEI_UNAVAILABLE`。

**Acceptance Scenarios**:

1. **Given** JEI Runtime 可用，**When** list 默认分页，**Then** 返回 items 数组与分页元数据，单页 ≤64（可调，硬顶 256）。
2. **Given** `query`/`namespace`/`tag` 过滤，**When** list，**Then** 结果均匹配过滤条件。
3. **Given** 无 JEI 或专用服务端，**When** list，**Then** `JEI_UNAVAILABLE`。

---

### User Story 2 - 单物品详情含 tags (Priority: P2)

按 registry id 取单物品详情，含完整 tags、mod、可得的 creative tabs。

**Why this priority**: 分类信号主要在 get。

**Independent Test**: get `minecraft:diamond` 含 tags；未知 id → `ITEM_NOT_FOUND`。

**Acceptance Scenarios**:

1. **Given** Runtime 可用，**When** get 已知物品，**Then** 含 id、displayName、modId、tags（数组）、creativeTabs（可得时）。
2. **Given** 未知 id，**When** get，**Then** `ITEM_NOT_FOUND`。

---

### User Story 3 - 产出配方列表与详情 (Priority: P3)

按物品 id 列出以其为**产出**的 JEI 配方；再按配方 id 取详情（类别、输入/输出摘要）。

**Why this priority**: 配方是整合包查询核心差异化能力。

**Independent Test**: listForResult `minecraft:stick` 非空；get 返回与列表一致的条目。

**Acceptance Scenarios**:

1. **Given** Runtime 可用，**When** listForResult 常见可合成物品，**Then** 返回含 category 的配方摘要列表。
2. **Given** 列表中的 recipe id，**When** get，**Then** 返回详情（至少 category + inputs/outputs 摘要）。
3. **Given** 无 JEI，**When** 配方接口，**Then** `JEI_UNAVAILABLE`。

---

### Edge Cases

- Runtime 尚未就绪（主菜单过早）：`JEI_UNAVAILABLE` 或 `JEI_NOT_READY`。
- 大包 list：必须分页，禁止一次返回全库。
- HTTP 线程不得直接碰 JEI：须调度到客户端主线程。
- 不做原料反查、流体、GUI 坐标。
- capabilities 中 items/recipes 仅在 Runtime 可用时 available=true。

## Requirements *(mandatory)*

- **FR-001**: `fusion.items.list` / `fusion_list_items`：分页 + query/namespace/tag；无全量 tags。
- **FR-002**: `fusion.items.get` / `fusion_get_item`：含完整 tags 等。
- **FR-003**: `fusion.recipes.listForResult` / `fusion_list_recipes_for`：仅产出方向。
- **FR-004**: `fusion.recipes.get` / `fusion_get_recipe`：单条详情。
- **FR-005**: 无 JEI/无 Runtime → `JEI_UNAVAILABLE`（或 NOT_READY）。
- **FR-006**: HTTP 与 MCP 同源；建立在 001 鉴权之上。
- **FR-007**: capabilities `tools.items`/`tools.recipes` 随 Runtime 更新。
- **FR-008**: JEI 仅 compileOnly + 开发 localRuntime；不打包进发布 jar。

## Success Criteria *(mandatory)*

- **SC-001**: Runtime 可用时 list 首页 <3s（本机）。
- **SC-002**: 无 JEI 时物品/配方调用 100% 明确错误。
- **SC-003**: get 的 tags 非空（对有 tag 的原版物品）。
- **SC-004**: stick 等物品的产出配方 list 至少 1 条。
- **SC-005**: 分页查询不卡死游戏。

## Assumptions

- 物品索引以 JEI `getAllItemStacks()` 为准。
- 配方查找用 OUTPUT focus + JEI RecipeManager。
- 专用服务端无 JEI Runtime（与计划能力矩阵一致）。
