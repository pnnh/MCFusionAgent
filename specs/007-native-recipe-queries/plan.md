# Implementation Plan: 原生产出配方查询

**Branch**: `007-native-recipe-queries` | **Date**: 2026-12-19 | **Spec**: [spec.md](spec.md)

## Summary

用 `RecipeManager` 建立产出物品索引；客户端从已同步配方读取，专用服务端从服务器配方读取；`RecipeHolder.id()` 作为稳定 id；重载失效；capabilities 不再用 JEI 门闩配方。

## Technical Context

**Language/Version**: Java 21 / MC 1.21.1  
**Primary Dependencies**: 无新增  
**Testing**: 索引/DTO 单测 + `runServer`/`runClient`  
**Constraints**: 未就绪禁止空成功；Ingredient 只读；游戏线程  
**Scale/Scope**: 产出配方 list/get；不做 JEI 独有分类

## Constitution Check

通过：原生配方不依赖 JEI；线程安全；查询范围。

## Project Structure

```text
src/main/java/pnnh/mcfusionagent/query/NativeRecipeQueries.java
src/main/java/pnnh/mcfusionagent/query/RecipeIndex.java
src/main/java/pnnh/mcfusionagent/rpc/RecipeHandlers.java
```

## Complexity Tracking

无。
