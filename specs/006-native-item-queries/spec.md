# Feature Specification: 原生物品查询

**Feature Branch**: `006-native-item-queries`

**Created**: 2026-12-19

**Status**: Implemented

**Input**: User description: "接受简化 JEI 依赖并补齐专用服务端能力的建议。按实现复杂度拆 feature。本切片：客户端 25610 与专用服务端 25611 均可在无 JEI 时查询注册表物品；JEI 不再作为物品查询门闩；图标仍仅客户端；图标在专用服使用明确的客户端渲染错误码。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 无 JEI 分页列出物品 (Priority: P1)

外部工具在客户端桥（25610）或专用服务端桥（25611）上分页列出已注册物品。不要求安装 JEI。可按关键词、namespace、tag 过滤；列表项含 id、displayName、modId，不含全量 tags。图标开启时附带 `iconUrl`，但专用服务端不能真正提供 PNG。

**Why this priority**: 物品枚举是详情与后续配方查询的入口；无 JEI 与专用服务端是本切片的核心缺口。

**Independent Test**: 不安装 JEI 启动客户端或专用服务端，在注册表可用后调用 `fusion.items.list`，得到非空分页。

**Acceptance Scenarios**:

1. **Given** 物品注册表可用且未安装 JEI，**When** list 默认分页，**Then** 返回 items 数组与分页元数据，单页默认 64、硬顶 256。
2. **Given** `query` / `namespace` / `tag` 过滤，**When** list，**Then** 结果均匹配过滤条件。
3. **Given** 专用服务端且未安装 JEI，**When** list，**Then** 成功返回物品页，而不是 JEI 不可用。
4. **Given** 物品标签尚未绑定，**When** 使用 `tag` 过滤，**Then** 返回未就绪错误，而不是空成功。

---

### User Story 2 - 单物品详情含 tags (Priority: P2)

外部工具按 registry id 获取单个物品详情，含 modName、tags、creativeTabs（可为空数组）以及可选 `iconUrl`。

**Why this priority**: 详情是标签查询的正式入口；constitution 要求全量 tags 只在 get 返回。

**Independent Test**: 对 `minecraft:diamond` 调用 `fusion.items.get`，返回含 tags 的详情。

**Acceptance Scenarios**:

1. **Given** 物品存在于注册表，**When** get，**Then** 返回 id、displayName、modId、modName、tags、creativeTabs。
2. **Given** 未知或非法 id，**When** get，**Then** `ITEM_NOT_FOUND`。
3. **Given** 标签尚未绑定，**When** get，**Then** 返回未就绪错误，而不是把空 tags 当作真实数据。

---

### User Story 3 - 能力探测与图标错误语义 (Priority: P3)

外部工具通过 capabilities 确认物品组可用，不再依赖 JEI 是否安装。图标仍只在客户端可用；专用服务端图标请求返回明确的客户端渲染不可用错误。

**Why this priority**: 工具需要知道物品查询已经可用，同时不能把图标失败误报成 JEI 缺失。

**Independent Test**: 无 JEI 的专用服务端 capabilities 中 `tools.items.available=true`（注册表就绪后）；图标 GET 返回客户端渲染错误。

**Acceptance Scenarios**:

1. **Given** 物品注册表就绪且无 JEI，**When** capabilities，**Then** `tools.items.available=true`。
2. **Given** 专用服务端，**When** 请求物品图标，**Then** 返回客户端渲染不可用，而不是 `JEI_UNAVAILABLE`。
3. **Given** 客户端且图标开启，**When** 请求已知物品图标，**Then** 仍可按 registry 默认外观生成 PNG，不要求 JEI。

---

### Edge Cases

- 桥已启动但游戏实例尚未可调度：物品查询返回未就绪，而不是空列表。
- 查询线程不得直接扫描注册表；必须切到客户端主线程或服务端游戏线程。
- 专用服务端即使安装了 JEI，物品查询仍以注册表为准。
- 空气或空默认堆栈不出现在列表中。
- `creativeTabs` 本切片仍可返回空数组。

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: `fusion.items.list` 与 `fusion.items.get` MUST 以游戏物品注册表为默认数据源，客户端与专用服务端均可调用。
- **FR-002**: 物品查询 MUST NOT 要求安装 JEI 或 JEI Runtime 就绪。
- **FR-003**: 列表 MUST 支持 `query`、`namespace`、`tag`、`page`、`pageSize`；默认 pageSize 64，硬顶 256；list MUST NOT 附带全量 tags。
- **FR-004**: get MUST 在 tags 已绑定时返回全量 tags；未知物品 MUST 返回 `ITEM_NOT_FOUND`。
- **FR-005**: 注册表或标签尚未就绪时，依赖它们的查询 MUST 返回未就绪错误，MUST NOT 以空成功代替。
- **FR-006**: `tools.items` 的可用性 MUST 取决于原生物品数据是否就绪，MUST NOT 取决于 JEI。
- **FR-007**: 物品图标 MUST 仍仅客户端可用；专用服务端 MUST 使用客户端渲染不可用错误码，MUST NOT 借用 `JEI_UNAVAILABLE`。
- **FR-008**: 图标解析 MUST 使用注册表默认物品外观，MUST NOT 要求 JEI。
- **FR-009**: 访问注册表与标签的工作 MUST 调度到合适的游戏线程。
- **FR-010**: HTTP 与 MCP 对物品查询 MUST 同源；MCP 描述 MUST 不再声称物品来自 JEI。

### Key Entities

- **ItemSummary**: 列表项，含 id、displayName、modId、可选 iconUrl。
- **ItemDetail**: 详情，额外含 modName、tags、creativeTabs。
- **ItemPage**: 分页结果，含 items、page、pageSize、total、totalPages。

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 无 JEI 的专用服务端在就绪后，100% 的合法物品列表请求返回分页结果而非 JEI 错误。
- **SC-002**: 无 JEI 的客户端在就绪后，可完成一次列表与一次详情查询。
- **SC-003**: 标签未就绪时，带 tag 过滤或详情查询的失败可被调用方明确识别为“稍后再试”。
- **SC-004**: 专用服务端图标失败原因可与 JEI 缺失区分开。

## Assumptions

- 现有分页、过滤与 JSON 字段名保持兼容。
- 本切片不改变产出配方查询；配方仍按 003 的 JEI 门闩，直到 007。
- JEI 物品视图增强留给 008。
- `creativeTabs` 空数组可接受。
- 配方/世界未就绪不影响纯注册表物品列表，但 tags 未绑定会影响 get 与 tag 过滤。
