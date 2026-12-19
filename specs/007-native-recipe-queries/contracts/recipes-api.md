# Contract: Native Recipes

## `fusion.recipes.listForResult`
params: `item`

返回 `item`、`recipes[]`（`id`、`categoryId`、`categoryTitle`）、`total`。

## `fusion.recipes.get`
params: `item`、`recipeId`

返回详情：`inputs`、`outputs`。

## 错误
| 码 | 何时 |
|----|------|
| `RECIPES_NOT_READY` | 配方尚未加载或客户端尚未同步 |
| `ITEM_NOT_FOUND` | 未知物品 |
| `RECIPE_NOT_FOUND` | recipeId 不存在，或不属于该产出物品 |
| `INVALID_REQUEST` | 缺参 |
