# Implementation Plan: Complexity Analyzer 成本查询

**Branch**: `002-ca-cost-query` | **Date**: 2026-11-30 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/002-ca-cost-query/spec.md`

## Summary

在已有 001 桥接上增加 `fusion.cost.get` / `fusion.cost.status`（及 MCP 工具），经 optional 依赖调用 Complexity Analyzer 的 `ComplexityAnalyzerAPI`：暴露 score + tier；门控未安装 / 未就绪；更新 capabilities 中 `tools.cost`。不做 craft tree。

## Technical Context

**Language/Version**: Java 21，Minecraft 1.21.1，NeoForge 21.1.251

**Primary Dependencies**: 现有 bridge；CA `compileOnly` + 开发 `localRuntime`：`maven.modrinth:complexity-analyzer:0.9.6-alpha-1.21.1`

**Storage**: N/A（只读 CA 分析结果）

**Testing**: JUnit 测 CostDto 序列化（Infinity/-1）与错误码分支（mock/门面）；E2E 见 quickstart（需 CA localRuntime）

**Target Platform**: 逻辑服务端（专用或集成）；纯客户端无分析引擎时返回错误

**Project Type**: 单模块 NeoForge 模组

**Performance Goals**: 单次查询本机 <2s；API 标明线程安全，避免额外回主线程除非解析 Item 需要

**Constraints**: optional CA；禁止把 -1 当真实成本；JSON 须可表示 Infinity

**Scale/Scope**: get + status + capabilities 更新；无 tree/list/export

## Constitution Check

| 原则 | 结果 |
| --- | --- |
| I. Independent Mod | 通过。无 CA 仍可加载；成本接口错误码返回。 |
| II. Dual External Interface | 通过。HTTP + MCP 同源。 |
| III. Query-First | 通过。仅 score+tier 查询。 |
| IV. Safe Optional Integration | 通过。`compat/complexity/` + compileOnly；哨兵值门控。 |
| V. Thread Safety | 通过。沿用 CA 线程安全读；不阻塞 tick。 |
| VI. Spec-Driven / AGPL | 通过。CA 为 LGPL，不重打包进发布 jar。 |

Phase 1 复检：通过。

## Project Structure

### Documentation (this feature)

```text
specs/002-ca-cost-query/
├── plan.md / research.md / data-model.md / quickstart.md
├── contracts/cost-api.md
├── checklists/requirements.md
└── tasks.md
```

### Source Code

```text
src/main/java/pnnh/mcfusionagent/
├── compat/complexity/
│   ├── ComplexityAccess.java      # isPresent / isReady / query facade
│   └── package-info.java
├── rpc/
│   ├── CostHandlers.java          # fusion.cost.get / status
│   └── CapabilitiesHandler.java   # update tools.cost availability
├── bridge/mcp/McpHttpHandler.java # register cost tools
└── query/CostDto.java             # JSON helpers for score/tier
```

**Structure Decision**: 门面隔离 CA 类型；handlers 只依赖门面 + 原版 Item 解析。

## Complexity Tracking

无。
