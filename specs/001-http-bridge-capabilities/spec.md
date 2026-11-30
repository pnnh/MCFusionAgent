# Feature Specification: HTTP 桥接与能力探测

**Feature Branch**: `001-http-bridge-capabilities`

**Created**: 2026-11-30

**Status**: Implemented

**Input**: User description: "依据 docs/plan/mcp-fusion-agent.md 的 P1：模组内 Java 监听独立端口提供普通 HTTP；写入发现文件；提供 health 与 fusion.capabilities / fusion_get_status；同进程可挂 MCP HTTP 传输暴露同一 status 工具。不依赖 Node、不依赖 MCPFabric。本 feature 不做 JEI/CA 查询与写入。"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - 游戏外用普通 HTTP 确认服务存活 (Priority: P1)

整合包作者或自动化脚本在本机启动带本模组的游戏（客户端进世界，或专用服务端启动）后，无需安装 Node 或其它伴生进程，即可向本机约定端口发起健康检查请求，并收到明确的「存活」响应。

**Why this priority**: 没有可从游戏外打通的存活信号，后续能力探测与查询都无法验证；这是 P1 的最小切片。

**Independent Test**: 仅安装本模组，启动游戏并进入可用状态后，用任意 HTTP 客户端请求健康检查端点，确认成功响应；进程退出后请求失败。

**Acceptance Scenarios**:

1. **Given** 游戏已加载本模组且世界/服务端已进入可运行状态，**When** 客户端对本机约定端口请求健康检查，**Then** 收到成功响应（含可识别的存活信息）。
2. **Given** 游戏进程已退出，**When** 再次请求同一健康检查地址，**Then** 连接失败或无法得到存活成功响应。
3. **Given** 未安装任何 Node 伴生程序、也未安装 MCPFabric，**When** 重复场景 1，**Then** 健康检查仍成功。

---

### User Story 2 - 鉴权与可选发现文件 (Priority: P2)

外部工具通过配置中的端口与 Bearer 令牌（`bridge.authToken`，或启动时写入 `latest.log` 的会话令牌）连接受保护接口。发现文件**默认关闭**（无伴生 Node 时不必须）；若用户在 toml 中开启 `writeDiscoveryFile`，则写入侧分路径的 JSON（含 URL 与 token），停止时删除本进程写过的文件。

**Why this priority**: 鉴权是安全底线；发现文件仅为可选便利，避免同机客户端/服务端抢写同一文件。

**Independent Test**: 默认配置下无发现文件仍能用日志/配置中的 token 调通 capabilities；开启发现后文件字段完整，停止后删除。

**Acceptance Scenarios**:

1. **Given** `writeDiscoveryFile=true` 且桥接 LISTENING，**When** 查看配置的发现路径，**Then** 文件存在且含 URL 与 token。
2. **Given** 正确令牌（配置或会话），**When** 访问受保护接口，**Then** 请求被接受。
3. **Given** 错误或缺失令牌，**When** 访问受保护接口，**Then** 请求被拒绝（非 2xx / 结构化错误）。
4. **Given** `writeDiscoveryFile=false`（默认），**When** 桥接启动成功，**Then** 不强制写入发现文件，仍可用 token 直连。

---

### User Story 3 - 查询能力矩阵（capabilities / status）(Priority: P3)

外部客户端调用统一的能力探测接口（普通 HTTP 的 `fusion.capabilities` 形态，以及 MCP 工具 `fusion_get_status`，二者语义一致），获得本模组版本、当前运行侧（客户端/服务端）、桥接是否在听、JEI / Complexity Analyzer /（若探测到）MCPFabric 是否在场，以及各组查询工具当前是否可用。在本 feature 范围内，JEI/CA 查询组报告为不可用并带错误码含义即可，不要求返回真实物品数据。

**Why this priority**: 能力探测是后续 JEI/CA feature 的门控契约；P1 先把「永远可用的 status」打通。

**Independent Test**: 仅本模组（无 JEI/无 CA）调用 capabilities；确认 status 成功且 JEI/CA 标记不可用；若开发环境装了 JEI，则 JEI 在场标记可为 true，但物品查询仍可不实现。

**Acceptance Scenarios**:

1. **Given** 服务已启动，**When** 经普通 HTTP 调用能力探测，**Then** 返回成功，并包含模组版本、运行侧、桥接状态、JEI/CA/MCPFabric 在场布尔值（或等价字段）。
2. **Given** 未安装 JEI，**When** 查看能力探测中的 JEI/物品查询可用性，**Then** 标明不可用（而非假装可查）。
3. **Given** 服务已启动且 MCP HTTP 入口可用，**When** 客户端调用 `fusion_get_status` 工具，**Then** 得到与 HTTP 能力探测语义一致的结果。
4. **Given** 未安装伴生 Node、未安装 MCPFabric，**When** 重复场景 1 与 3，**Then** 仍成功。

---

### Edge Cases

- 约定端口已被占用或权限不足时：MUST 在 `latest.log` 打 ERROR，MUST NOT 阻止游戏启动，MUST NOT 静默改绑未知端口；玩家进游戏后 MUST 在聊天区提醒一次；允许 toml 覆盖端口。
- 本机同时跑专用服务端进程与客户端进程：默认端口分别为 **25611** / **25610**，避免冲突。
- 本机单人（同一 JVM）：只起一条桥，使用**客户端**配置（默认 25610）。
- 仅主菜单、尚未进世界时：客户端桥接可已在听；JEI 等能力须如实反映未就绪。
- 服务停止时：MUST 释放端口；若曾写入发现文件则 MUST 删除。
- 非本机地址：默认只接受本机回环访问。
- 并发健康检查与 capabilities：MUST 不导致游戏卡死或崩溃。

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: 本模组 MUST 在游戏进程内启动对外 HTTP 服务；**客户端默认端口 25610**，**专用服务端默认端口 25611**（均可在对应 toml 中覆盖）；可用配置关闭监听。
- **FR-002**: 系统 MUST 提供健康检查接口，供外部确认服务存活。
- **FR-003**: 发现文件 MUST 默认关闭；仅当配置开启时写入可配置路径（侧分默认 `bridge-client.json` / `bridge-server.json`），至少含 URL 与鉴权令牌。写失败 MUST NOT 拆掉已成功的监听。
- **FR-004**: 受保护接口 MUST 校验鉴权令牌（配置固定值或启动时生成的会话值）；错误或缺失令牌 MUST 被拒绝。
- **FR-005**: 系统 MUST 提供能力探测（`fusion.capabilities` / `fusion_get_status`），返回版本、运行侧、桥接状态、JEI/CA/MCPFabric 在场与各工具组可用性。
- **FR-006**: 普通 HTTP 与 MCP（同进程 HTTP 传输）MUST 对 status/capabilities 使用同一套语义。
- **FR-007**: 本功能 MUST NOT 依赖 Node 伴生进程或 MCPFabric 才能启动对外服务。
- **FR-008**: 本功能 MUST NOT 实现 JEI 物品/配方查询或 Complexity Analyzer 成本查询（留给后续 feature）；若被调用，MUST 返回明确错误码或在 capabilities 中标为不可用。
- **FR-009**: 本功能 MUST NOT 提供修改游戏数据的写入接口。
- **FR-010**: 对外请求处理 MUST NOT 阻塞游戏主循环至不可接受程度（卡死 / 长时间无响应）。
- **FR-011**: 服务停止时 MUST 释放监听端口；若写过发现文件则 MUST 移除。
- **FR-012**: 绑定失败时 MUST NOT 阻止游戏启动；MUST 记 ERROR 日志，并在用户进游戏后聊天提醒一次。

### Key Entities

- **Bridge Endpoint**: 对外可达的本机服务入口（地址、端口、是否仅 loopback）。
- **Discovery Document**: 写在约定路径的连接说明（URL、token、可选版本/pid）。
- **Capability Report**: 一次探测结果：模组元数据、侧、依赖在场、工具组可用性与错误码提示。
- **Auth Token**: 启动时生成或持久化的密钥，用于保护非公开接口。

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 在仅安装本模组、无 Node、无 MCPFabric 的环境下，外部客户端能在服务启动后 **10 秒内**完成一次成功的健康检查。
- **SC-002**: 开启发现文件时，启动后 **3 秒内**出现且字段足以完成带鉴权探测；默认关闭时可用配置/日志中的 token 在 **10 秒内**完成探测。
- **SC-003**: 错误令牌访问受保护接口时，**100%** 被拒绝；正确令牌下能力探测成功率 **≥ 99%**（排除主动停服窗口）。
- **SC-004**: 能力探测响应能让调用方在**不阅读源码**的情况下判断：桥接是否在听、JEI/CA 查询本组是否可用。
- **SC-005**: 连续发起健康检查与能力探测（例如每秒数次、持续一分钟）时，游戏仍保持可操作，无崩溃。
- **SC-006**: 端口占用时游戏仍可进入；ERROR 日志与进服聊天提醒至少出现一次。

## Assumptions

- P0 空模组骨架已可 `runClient` / `runServer` 加载。
- 第一期默认只服务本机回环；远程访问不在本 feature 范围。
- MCP 传输采用客户端普遍支持的 HTTP 形态；仅支持 stdio 的客户端不在本 feature 必须支持之列。
- JEI / CA 的「在场」可通过模组列表探测。
- 配置以 NeoForge `mcfusionagent-client.toml` / `mcfusionagent-server.toml` 为准；发现文件默认关闭。
