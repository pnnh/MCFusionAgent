# Implementation Plan: JEI 物品与产出配方

**Branch**: `003-jei-items-recipes` | **Date**: 2026-11-30 | **Spec**: [spec.md](spec.md)

## Summary

经 `@JeiPlugin` 捕获 `IJeiRuntime`；客户端主线程执行物品/配方查询；暴露 list/get 物品与产出配方；更新 capabilities。

## Technical Context

**Language/Version**: Java 21 / MC 1.21.1 / NeoForge 21.1.251  
**Primary Dependencies**: JEI `compileOnly` + localRuntime 19.70.0.469（已有）  
**Testing**: 分页/过滤单测；E2E 需 `runClient`  
**Constraints**: CLIENT + Runtime；HTTP→主线程；pageSize 默认 64 硬顶 256

## Constitution Check

通过（optional JEI、双接口、查询范围、错误码、主线程短超时）。

## Project Structure

```text
compat/jei/FusionJeiPlugin.java
compat/jei/JeiAccess.java
rpc/ItemHandlers.java
rpc/RecipeHandlers.java
query/ItemDtos.java / RecipeDtos.java
```

## Complexity Tracking

无。
