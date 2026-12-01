# Contract: Items & Recipes

## `fusion.items.list`
params: `query?`, `namespace?`, `tag?`, `page?` (0-based default 0), `pageSize?` (default 64, max 256)

Each item includes `id`, `displayName`, `modId`, and when icons enabled: `iconUrl`.

## `fusion.items.get`
params: `item` (registry id)

Detail adds `modName`, `tags`, `creativeTabs`, and `iconUrl` when icons enabled.

Icons: see [005 icon-api](../../005-item-icon-cache/contracts/icon-api.md).

## `fusion.recipes.listForResult`
params: `item`

## `fusion.recipes.get`
params: `item` (产出物品，用于重找), `recipeId`

错误：`JEI_UNAVAILABLE` / `JEI_NOT_READY` / `ITEM_NOT_FOUND` / `RECIPE_NOT_FOUND`
