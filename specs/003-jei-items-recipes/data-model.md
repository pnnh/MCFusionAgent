# Data Model: JEI 物品/配方

## ItemSummary（list）
id, displayName, modId

## ItemDetail（get）
+ modName?, tags[], creativeTabs[]

## ItemPage
items[], page, pageSize, total, totalPages

## RecipeSummary
id, categoryId, categoryTitle

## RecipeDetail
+ inputs[] (item ids or `{tag}`), outputs[] (item ids)
