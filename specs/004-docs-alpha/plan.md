# Implementation Plan: Alpha 文档与错误码说明

**Branch**: `004-docs-alpha` | **Date**: 2026-11-30 | **Spec**: [spec.md](spec.md)

## Summary

在 `docs/` 下交付 alpha 用户文档：错误码表、HTTP/MCP 配置指南、MCPFabric 共存说明、版本说明与索引；同步更新 `docs/plan` 状态。无 Java 行为变更。

## Technical Context

**Language/Version**: Markdown 文档；对照 Java 21 / MC 1.21.1 / NeoForge 21.1.251 / mod `0.1.0`  
**Storage**: `docs/*.md`；规格在 `specs/004-docs-alpha/`  
**Testing**: 人工核对错误码与 `ErrorCodes.java` 一致；链接可达  
**Constraints**: 中文；不引入伴生 Node；不改 RPC 语义  

## Constitution Check

文档须与项目原则一致：独立于 MCPFabric、错误码而非静默失败、分端端口、发现文件可选。

## Project Structure

```text
docs/
  README.md                 # 用户文档索引
  error-codes.md
  http-mcp-guide.md
  mcpfabric-coexistence.md
  version.md                # alpha 版本说明
  plan/                     # 既有规划（更新状态）
specs/004-docs-alpha/
```

## Complexity Tracking

无额外复杂度。
