# Feature Specification: Alpha 文档与错误码说明

**Feature Branch**: `004-docs-alpha`

**Created**: 2026-11-30

**Status**: Implemented

**Input**: User description: "依据 docs/plan P4：交付错误码表、版本说明、HTTP/MCP 配置文档、与 MCPFabric 共存说明，作为 alpha 文档产出。不新增查询 RPC；不引入伴生 Node。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 查错误码含义 (Priority: P1)

整合包作者或工具开发者在收到 `JEI_UNAVAILABLE` / `CA_NOT_READY` 等结构化错误后，能在项目文档中查到含义、典型触发条件与建议处理，而无需阅读源码。

**Independent Test**: 打开错误码表，对每个已实现错误码都能找到说明行。

**Acceptance Scenarios**:

1. **Given** RPC/MCP 返回某错误码，**When** 查阅错误码文档，**Then** 能对应到说明与建议动作。
2. **Given** capabilities 中 `tools.*.error` 字段，**When** 对照同一错误码表，**Then** 语义一致。

---

### User Story 2 - 按文档配置并连接 HTTP/MCP (Priority: P1)

新用户根据配置指南完成端口/鉴权设置，并用 curl 或 MCP 客户端完成一次 health + capabilities，无需猜测发现文件是否必需。

**Independent Test**: 仅按文档中的步骤（不用读 Java）完成一次成功探测。

**Acceptance Scenarios**:

1. **Given** 默认分端端口，**When** 按指南连接，**Then** 客户端 25610 / 专用服 25611 说明清晰。
2. **Given** 发现文件关闭，**When** 使用 authToken 或日志会话 token，**Then** 仍能鉴权成功。

---

### User Story 3 - 理解与 MCPFabric 共存 (Priority: P2)

已安装或考虑安装 MCPFabric 的用户能明确：本模组与之独立、端口不同、不互相依赖；何时只需本模组、何时另装 MCPFabric。

**Independent Test**: 读共存文档后能回答「是否必须装 MCPFabric」→ 否。

**Acceptance Scenarios**:

1. **Given** 仅本模组，**When** 查阅共存说明，**Then** 确认可独立使用查询能力。
2. **Given** 需要 MCPFabric 的控制/观察能力，**When** 查阅共存说明，**Then** 知需另装且端口错开。

---

### User Story 4 - 了解 alpha 版本范围 (Priority: P2)

读者能知道当前 `0.1.0` alpha 覆盖哪些能力、明确非目标（写入、伴生 Node、远程绑定等）。

**Independent Test**: 版本说明列出已交付 feature 与非目标清单。

## Edge Cases

- 文档与代码错误码集合不一致 → 以 `ErrorCodes.java` 为准并在表中全覆盖。
- 旧 quickstart 仍提强制 bridge.json → 由本 feature 统一文档入口并指向已更新的 001–003 quickstart。

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: MUST 提供完整错误码表（代码、含义、典型场景、建议处理）。
- **FR-002**: MUST 提供 HTTP/MCP 配置与连接指南（分端端口、toml 项、鉴权、端点一览）。
- **FR-003**: MUST 提供与 MCPFabric 共存说明（独立、端口、能力边界）。
- **FR-004**: MUST 提供 alpha 版本说明（版本号、已交付、非目标、兼容环境）。
- **FR-005**: MUST 提供 `docs/` 索引，便于从计划目录跳转到用户文档。
- **FR-006**: MUST NOT 在本 feature 新增游戏内 RPC 行为（纯文档；若发现文档与实现不符则改文档或记偏差）。

### Key Entities

- **Error Code Entry**: code + meaning + when + action
- **Config Key**: toml 路径、默认值、侧（client/server）
- **Coexistence Profile**: 仅本模组 / 本模组+JEI/CA / 另装 MCPFabric

## Success Criteria *(mandatory)*

- **SC-001**: `ErrorCodes.java` 中每个公开常量在错误码表中有一行。
- **SC-002**: 陌生人仅凭 `docs/` 能在 15 分钟内完成一次带鉴权的 capabilities 调用（本地已跑游戏的前提下）。
- **SC-003**: 共存文档明确写出「不依赖 MCPFabric」与默认端口差。
- **SC-004**: 版本说明标明 Minecraft/NeoForge 目标版本与 alpha 范围。

## Assumptions

- 运行时行为已由 001–003 与桥接分端配置交付；本 feature 只整理对外文档。
- 语言：中文为主（与 AGENTS.md 一致）。
