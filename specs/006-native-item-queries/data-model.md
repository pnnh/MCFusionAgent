# Data Model: 原生物品查询

## ItemSummary（list）

- `id`：registry id
- `displayName`
- `modId`
- `iconUrl`（图标开启时）

## ItemDetail（get）

- ItemSummary 全部字段
- `modName`
- `tags[]`
- `creativeTabs[]`（本切片允许空数组）

## ItemPage

- `items[]`
- `page`、`pageSize`、`total`、`totalPages`

## 就绪状态

- 注册表可枚举：允许无 tag 过滤的 list
- 标签已绑定：允许 get 与 `tag` 过滤
