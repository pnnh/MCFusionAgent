<!--
Sync Impact Report
- Version change: 1.0.0 → 2.0.0 (MAJOR: JEI 不再作为物品/配方查询的硬门闩)
- Modified principles: I（独立安装即可提供原生物品/配方查询）、IV（JEI 错误码仅约束 JEI 增强）
- Added sections: none
- Removed sections: none
- Follow-up TODOs: 006/007/008 specs 落地原生查询与可选 JEI 增强
-->

# MCFusionAgent Constitution

## Core Principles

### I. Independent Mod, Optional Coexistence

本模组 MUST 可单独安装并提供自身对外接口。MUST NOT 在运行时硬依赖 MCPFabric（不 fork、不 JiJ、不挂其 router、不要求其 Node server）。物品与产出配方查询 MUST 可由本模组基于游戏原生注册表与配方数据提供，MUST NOT 把 JEI 当作这些查询的硬依赖。与 MCPFabric / JEI / Complexity Analyzer 的关系均为可选共存。缺失 Complexity Analyzer 时，成本能力 MUST 以结构化错误码拒绝。缺失 JEI 时，JEI 增强 MUST 以结构化错误码拒绝；原生物品/配方查询 MUST 仍可用（在原生数据就绪的前提下）。禁止静默空成功冒充真实业务数据。

### II. Dual External Interface (HTTP First-Class)

游戏外客户端 MUST 能通过**普通 HTTP**与**MCP**访问同一套能力（同源 handler）。普通 HTTP 为一等公民，不得仅作为内部桥接。第一期 MUST NOT 要求伴生 Node MCP server；stdio 薄适配仅在明确需要时另立功能。默认监听独立端口（客户端 `25610`、专用服务端 `25611`），发现信息写入约定发现文件，并与 MCPFabric 默认端口错开。

### III. Query-First Scope Discipline

第一期对外能力以**查询**为界（物品 / 产出配方 / 复杂度等）。写入与控制面能力可规划于后续 feature，但不得在未立 spec 的情况下混入查询交付。产出配方第一期仅「物品作为产出」；成本第一期仅 score + tier。

### IV. Safe Optional Integration

对 JEI、Complexity Analyzer 等第三方：编译期 `compileOnly`，开发运行可用 `localRuntime`，发布产物 MUST NOT 打包第三方模组代码。第三方类型 MUST 隔离在 `compat/<area>/`。JEI 增强未安装、未就绪，或专用服务端无 JEI Runtime 时，显式 JEI 增强调用 MUST 返回明确错误码（如 `JEI_UNAVAILABLE` / `JEI_NOT_READY`）。Complexity Analyzer 缺失或未就绪时 MUST 返回 `CA_UNAVAILABLE` / `CA_NOT_READY`。禁止把哨兵值（如 `-1`）当作真实业务数据。原生物品/配方查询 MUST NOT 因 JEI 缺失而拒绝。

### V. Game-Thread Safety & Observability

嵌入式 HTTP/MCP 处理 MUST NOT 阻塞游戏主 tick；需访问游戏状态时 MUST 在合适线程调度（客户端主线程或服务端游戏线程）。对外接口 MUST 提供健康检查与能力探测（capabilities/status），便于游戏外客户端确认服务是否可用及各组能力是否就绪。

### VI. Spec-Driven Delivery & AGPL Compliance

功能交付 MUST 走 Speckit：`specify → plan → tasks → implement`（可选 clarify / analyze / checklist）。许可证为 **AGPL-3.0-or-later**；依赖与重打包选择 MUST 符合 AGPL 与上游许可。规划文档在 `docs/plan/`；开工后的权威规格在 `specs/`。

## Additional Constraints

- 目标环境：Minecraft **1.21.1** + NeoForge **`21.1.251+`**，Java 21，ModDevGradle；坐标 `mod_id=mcfusionagent`，`group=pnnh.mcfusionagent`。
- `tags` 全量仅在单物品 get 返回；list 可支持 tag 过滤但 MUST NOT 附带全量 tags。
- MCP 工具命名与 RPC 对齐：`fusion_*` ↔ `fusion.*`。
- 默认鉴权：loopback + bearer token（细节在 feature spec / plan 中落地）；不得默认对非本机开放无鉴权写接口（第一期无写接口）。
- 物品图标仍仅客户端渲染；专用服务端 MUST 用明确错误码拒绝，不得借用 JEI 缺失码。

## Development Workflow

1. 大方向变更先更新 `docs/plan/` 并升版本说明。
2. 每个可交付切片在 `specs/NNN-short-name/` 立 spec，再 plan / tasks，再实现。
3. 实现对照 constitution 做合规自检：独立安装、HTTP 一等、可选依赖错误码、线程安全、不引入 MCPFabric 硬依赖。
4. 中文回复与中文规格文档（与 `AGENTS.md` 一致）。

## Governance

本 constitution 优先于临时约定与口头偏好。修正须：更新本文件版本号（语义化）、顶部 Sync Impact Report、以及受影响的 plan/spec。评审与实现检查以本文件原则为门禁；无法满足时 MUST 在 feature plan 的 Constitution Check 中显式记录例外与理由。

**Version**: 2.0.0 | **Ratified**: 2026-11-30 | **Last Amended**: 2026-12-19
