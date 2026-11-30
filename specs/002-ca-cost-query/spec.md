# Feature Specification: Complexity Analyzer 成本查询

**Feature Branch**: `002-ca-cost-query`

**Created**: 2026-11-30

**Status**: Implemented

**Input**: User description: "依据 docs/plan/mcp-fusion-agent.md 的 P2：通过普通 HTTP 与 MCP 暴露 Complexity Analyzer 的成本查询（score + tier）。未安装或未就绪时返回错误码。不做 craft tree / shopping list。依赖已有 bridge（001）。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 查询物品成本 score + tier (Priority: P1)

整合包作者或外部工具在已安装 Complexity Analyzer、且其分析已完成的服务端（或单人集成服务端）上，通过已有桥接调用成本查询，传入物品 id，得到数值 score 与难度 tier，并可判断结果是否有效。

**Why this priority**: P2 的核心交付；没有单物品成本查询则后续批量/状态接口价值有限。

**Independent Test**: 安装本模组 + CA，等分析就绪后，对 `minecraft:diamond` 等已知物品调用成本查询，得到有限非负 score 与非空 tier。

**Acceptance Scenarios**:

1. **Given** CA 已安装且分析就绪，**When** 查询有效原版物品成本，**Then** 返回成功载荷，含 `item`、`score`、`tier`、`ready=true`，且不得把哨兵值 `-1` 当成真实成本。
2. **Given** CA 已安装且分析就绪，**When** 查询未知或不存在的物品 id，**Then** 返回明确错误（如物品未找到），而非伪造成本。
3. **Given** 正确鉴权，**When** 经普通 HTTP RPC 与 MCP 工具分别查询同一物品，**Then** 语义一致（同源 handler）。

---

### User Story 2 - 成本引擎状态探测 (Priority: P2)

外部客户端在调用具体物品成本前，先查询成本子系统状态：CA 是否在场、分析是否就绪、可选 API/模组版本提示，以便决定轮询或告错。

**Why this priority**: 分析可能持续数十秒；状态接口避免把「未就绪」误当成「无成本」。

**Independent Test**: 无 CA 时状态显示不可用；有 CA 未就绪时 `ready=false`；就绪后 `ready=true`。

**Acceptance Scenarios**:

1. **Given** 未安装 CA，**When** 调用成本状态或成本 get，**Then** 得到 `CA_UNAVAILABLE`（或等价错误码），capabilities 中 cost 不可用。
2. **Given** 已安装 CA 但分析未完成，**When** 调用成本状态，**Then** `present=true` 且 `ready=false`；调用 get 返回未就绪错误，而非 `-1` 分数。
3. **Given** 分析完成后，**When** 再调状态，**Then** `ready=true`，且 capabilities 中 cost 可用。

---

### User Story 3 - capabilities 反映成本可用性 (Priority: P3)

`fusion.capabilities` / `fusion_get_status` 中的 `tools.cost` 随 CA 在场与就绪状态更新：仅在可真实查询时 `available=true`。

**Why this priority**: 与 001 契约对齐，避免客户端空调用。

**Independent Test**: 对比无 CA / 未就绪 / 就绪三种环境下的 capabilities。

**Acceptance Scenarios**:

1. **Given** 无 CA，**When** 读 capabilities，**Then** `tools.cost.available=false` 且 error 为 `CA_UNAVAILABLE`。
2. **Given** CA 在场但未就绪，**When** 读 capabilities，**Then** `available=false` 且 error 表明未就绪（如 `CA_NOT_READY`）。
3. **Given** CA 就绪，**When** 读 capabilities，**Then** `tools.cost.available=true`。

---

### Edge Cases

- score 为 `Infinity`（不可获得）：返回时须可区分（如 `valid=false` + 明确标记），不得序列化为无法解析的 JSON。
- score 为 `-1`（未计算/不可算）：不得当作真实成本；返回 `valid=false` 与错误说明。
- 纯客户端、无逻辑服务器：成本查询应失败并说明需服务端分析（CA 为服务端引擎）。
- 并发查询：不得卡死游戏 tick。
- 不做 craft tree、shopping list、mob/geo 查询（超出本 feature）。

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: 系统 MUST 提供 `fusion.cost.get`（MCP：`fusion_get_cost`），入参含物品 id（registry 字符串），返回 score、tier、ready、valid 及可选 error。
- **FR-002**: 系统 MUST 提供 `fusion.cost.status`（MCP：`fusion_cost_status`），返回 CA 是否在场、`isReady`、以及足以排障的版本/侧信息。
- **FR-003**: 未安装 CA 时，成本相关调用 MUST 返回 `CA_UNAVAILABLE`（不得空成功）。
- **FR-004**: CA 已安装但 `isReady()==false` 时，MUST 返回 `CA_NOT_READY`（或 status 中 `ready=false`），禁止把 `-1` 当真实 score。
- **FR-005**: 本 feature MUST NOT 实现 craft tree / shopping list / mob / geo 查询。
- **FR-006**: HTTP 与 MCP MUST 共用同一成本 handler 语义。
- **FR-007**: `fusion.capabilities` 中 `tools.cost.available` MUST 仅在 CA 在场且就绪时为 true。
- **FR-008**: CA 依赖 MUST 为 optional（compileOnly + 开发 localRuntime），发布 jar MUST NOT 打包 CA。
- **FR-009**: 成本查询 MUST 建立在已有 001 桥接之上（鉴权、端口、发现文件不变）。

### Key Entities

- **CostReport**: 单物品成本结果（item、score、tier、ready、valid、error?）。
- **CostEngineStatus**: CA 在场、就绪、版本提示。
- **ItemRef**: 稳定 registry id（如 `minecraft:diamond`）。

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 在 CA 就绪的环境下，对常见原版物品的单次成本查询在 **2 秒内**返回（本机 loopback）。
- **SC-002**: 无 CA 时，成本 get/status **100%** 返回明确不可用错误，无假分数。
- **SC-003**: 未就绪时 **0%** 的成功响应把 `-1` 标为有效 score。
- **SC-004**: HTTP 与 MCP 对同一物品的 score/tier 一致。
- **SC-005**: 连续查询（每秒数次、一分钟）不导致服务端卡死或崩溃。

## Assumptions

- 001 HTTP/MCP 桥接已可用。
- CA 公开 API：`ComplexityAnalyzerAPI` / `items().getComplexity` / `getCategory` / `isReady`（见上游 API 文档）。
- 物品 id 使用 Minecraft registry 字符串；本 feature 不解析 JEI 变体/NBT 复杂匹配。
- tier 以 CA 的 category 名称字符串对外暴露。
- 开发环境通过 Modrinth Maven `compileOnly` + `localRuntime` 引入 CA。
