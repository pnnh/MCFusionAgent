# Feature Specification: JEI 可选增强

**Feature Branch**: `008-jei-optional-enhance`

**Created**: 2026-12-19

**Status**: Implemented

**Input**: User description: "JEI 降为可选增强。客户端 Runtime 就绪时可附加 JEI 视图；不得静默替换原生 id/分类。专用服务端即使安装 JEI 也不承诺 JEI Runtime。显式请求 JEI 增强而不可用时返回 JEI 错误码。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 默认结果保持原生 (Priority: P1)

无论是否安装 JEI，物品与配方默认结果仍是原生数据。JEI 就绪时可以附加额外字段，但不得改写原生 `id` / `categoryId`。

**Acceptance Scenarios**:

1. **Given** 客户端 JEI Runtime 就绪，**When** 查询物品或配方，**Then** 主字段仍来自原生数据。
2. **Given** 未安装 JEI，**When** 查询物品或配方，**Then** 仍成功返回原生结果。

---

### User Story 2 - 显式 JEI 增强 (Priority: P2)

调用方可请求 JEI 增强信息。客户端 Runtime 就绪时返回 JEI 分类等附加数据；不可用时返回 `JEI_UNAVAILABLE` 或 `JEI_NOT_READY`。

**Acceptance Scenarios**:

1. **Given** 客户端 JEI 就绪，**When** 显式请求增强，**Then** 返回附加 JEI 信息。
2. **Given** 无 JEI 或专用服务端，**When** 显式请求增强，**Then** 返回 JEI 不可用/未就绪，原生查询仍可用。
3. **Given** 专用服务端安装了 JEI jar，**When** 查询物品/配方，**Then** 仍走原生数据，不要求 JEI Runtime。

---

### User Story 3 - 能力探测区分原生与 JEI (Priority: P3)

capabilities 分别报告原生 items/recipes 与 JEI 增强是否可用。

**Acceptance Scenarios**:

1. **Given** 无 JEI 但原生就绪，**When** capabilities，**Then** items/recipes 可用，JEI 增强不可用。
2. **Given** 客户端 JEI 就绪，**When** capabilities，**Then** 原生与 JEI 增强均可报告为可用。

---

### Edge Cases

- JEI 独有、没有原生 RecipeHolder 的条目只出现在增强结果中。
- 增强失败不得导致原生查询失败。

## Requirements *(mandatory)*

- **FR-001**: 默认物品/配方结果 MUST 保持原生字段语义。
- **FR-002**: JEI 附加数据 MUST NOT 静默替换原生 id 与 categoryId。
- **FR-003**: 显式 JEI 增强在不可用时 MUST 返回 `JEI_UNAVAILABLE` 或 `JEI_NOT_READY`。
- **FR-004**: 专用服务端 MUST NOT 被要求提供 JEI Runtime。
- **FR-005**: capabilities MUST 能区分原生查询与 JEI 增强。
- **FR-006**: JEI 类型 MUST 仍隔离在 `compat/jei/`。

## Success Criteria *(mandatory)*

- **SC-001**: 无 JEI 时原生查询成功率不受影响。
- **SC-002**: 显式 JEI 增强失败可与原生查询失败区分。
- **SC-003**: 客户端 JEI 就绪时，调用方能拿到附加 JEI 信息且原生 id 不变。

## Assumptions

- 依赖 006 与 007。
- 不恢复 JEI 作为默认数据源。
- 不做流体、GUI 坐标布局。
