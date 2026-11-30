# Research: JEI 物品/配方

## Runtime 获取
- **Decision**: `@JeiPlugin` 实现 `IModPlugin`，`onRuntimeAvailable` / `onRuntimeUnavailable` 写入静态 `JeiAccess`。
- **Rationale**: JEI 官方发现机制；无 JEI 时类不被加载问题——插件类仍在 jar 中但仅 JEI 扫描；与 FloatingBackpack 相同模式。

## 主线程
- **Decision**: 查询在 `Minecraft.getInstance().execute` 上跑，HTTP 侧 `CompletableFuture.get(5s)`。
- **Rationale**: JEI/注册表非线程安全。

## 物品枚举
- **Decision**: `ingredientManager.getAllItemStacks()`，过滤后分页。
- **Rationale**: 计划「以 JEI 索引为准」。

## 产出配方
- **Decision**: `IFocusFactory.createFocus(OUTPUT, ITEM_STACK, stack)` → category lookup limitFocus → 每类 `createRecipeLookup.limitFocus.get()`。
- **Rationale**: JEI 标准「按产出查配方」。

## 配方 id
- **Decision**: `RecipeHolder` 用 `holder.id().location()`；否则 `categoryUid + ":" + index + ":" + hash`。get 时在同产出 focus 结果中匹配。
