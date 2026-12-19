# Research: 原生产出配方查询

## Decision: `RecipeManager` + 产出索引

- **Rationale**: 客户端同步后与专用服务端都能访问；ATM10 规模不能每次全表扫描。
- **Alternatives considered**: 继续 JEI layout；每次查询扫描全部配方。

## Decision: 配方 id = `RecipeHolder.id()`

- **Rationale**: 稳定、可重载后复现。
- **Alternatives considered**: JEI 合成 id（category#index#hash），不可作为长期契约。

## Decision: categoryId = RecipeType 注册 id

- **Rationale**: 原生类型稳定；JEI 分类留给增强。
- **Alternatives considered**: 用 JEI category uid。专用服务端不可用。

## Decision: 未进世界 / 无 RecipeManager 返回 `RECIPES_NOT_READY`

- **Rationale**: 空列表会被当成“没有配方”。
- **Alternatives considered**: 复用 `GAME_NOT_READY`。分开后调用方能区分物品标签与配方。

## Decision: 客户端 `RecipesUpdatedEvent`、服务端数据包重载后失效索引

- **Rationale**: 配方会热重载。
- **Alternatives considered**: 每次查询重建。大包成本高。
