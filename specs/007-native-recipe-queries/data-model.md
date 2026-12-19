# Data Model: 原生产出配方查询

## RecipeSummary
id, categoryId, categoryTitle

## RecipeList
item, recipes[], total

## RecipeDetail
id, item, categoryId, categoryTitle, inputs[], outputs[]

inputs/outputs 为物品 registry id 字符串。标签原料展开为物品 id。

## RecipeIndex
outputItemId → recipe summaries + holders；带 generation，重载后丢弃。
