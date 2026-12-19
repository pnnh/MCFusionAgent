# Implementation Plan: 原生物品查询

**Branch**: `006-native-item-queries` | **Date**: 2026-12-19 | **Spec**: [spec.md](spec.md)

## Summary

将 `fusion.items.list` / `get` 从 JEI 门闩改为游戏物品注册表；客户端与专用服务端共用查询；游戏线程调度；capabilities 的 items 不再依赖 JEI；图标改用注册表默认外观，专用服返回 `CLIENT_RENDER_UNAVAILABLE`。

## Technical Context

**Language/Version**: Java 21 / MC 1.21.1 / NeoForge 21.1.251  
**Primary Dependencies**: 无新增；JEI 仍为 compileOnly  
**Storage**: N/A  
**Testing**: JUnit 能力探测与分页；运行时 `runClient` / `runServer`  
**Target Platform**: 客户端 25610、专用服务端 25611  
**Project Type**: NeoForge 模组内嵌 HTTP/MCP  
**Performance Goals**: 列表查询在数秒内返回；ATM10 规模可接受一次注册表扫描  
**Constraints**: HTTP 线程不直接扫注册表；pageSize 硬顶 256；标签未就绪不得空成功  
**Scale/Scope**: 物品查询、图标错误语义、MCP/文档；不含配方原生查询

## Constitution Check

- I：单独安装即可查物品 — 通过  
- II：HTTP/MCP 同源 — 通过  
- III：仅查询 — 通过  
- IV：JEI 不再门闩物品；JEI 码留给增强 — 通过（constitution 2.0.0）  
- V：游戏线程调度 — 通过  
- VI：本切片有 spec/plan/tasks — 通过  

## Project Structure

```text
src/main/java/pnnh/mcfusionagent/query/NativeItemQueries.java
src/main/java/pnnh/mcfusionagent/query/GameThreads.java
src/main/java/pnnh/mcfusionagent/rpc/ItemHandlers.java
src/main/java/pnnh/mcfusionagent/rpc/CapabilitiesHandler.java
src/main/java/pnnh/mcfusionagent/icon/IconService.java
```

**Structure Decision**: 原生查询放 `query/`，JEI 兼容层保留给后续增强。

## Complexity Tracking

无。
