# Implementation Plan: JEI 可选增强

**Branch**: `008-jei-optional-enhance` | **Date**: 2026-12-19 | **Spec**: [spec.md](spec.md)

## Summary

保留 `compat/jei`；默认查询不调用 JEI。新增显式增强入口（RPC `fusion.jei.*` / MCP），仅客户端 Runtime 就绪可用。capabilities 增加 `tools.jei`。

## Technical Context

**Language/Version**: Java 21  
**Constraints**: JEI 类型隔离；专用服务端不承诺 Runtime  
**Testing**: capabilities 单测；有 JEI 的 runClient

## Constitution Check

通过：JEI 可选；错误码用于增强；类型隔离。

## Project Structure

```text
src/main/java/pnnh/mcfusionagent/rpc/JeiEnhanceHandlers.java
compat/jei/* 保留
```

## Complexity Tracking

无。
