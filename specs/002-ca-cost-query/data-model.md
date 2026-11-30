# Data Model: CA 成本查询

## CostReport（`fusion.cost.get` result）

| 字段 | 类型 | 说明 |
|------|------|------|
| item | string | 请求的 registry id |
| ready | bool | 引擎是否就绪 |
| valid | bool | 是否可作为真实成本使用 |
| score | number \| null | 有限分数；特殊值时为 null |
| scoreSpecial | string \| null | `infinity` / `nan` / 省略 |
| tier | string \| null | ComplexityCategory 名，如 `SIMPLE` |
| error | string \| null | `CA_UNAVAILABLE` / `CA_NOT_READY` / `ITEM_NOT_FOUND` / `UNCALCULABLE` / `UNOBTAINABLE` / … |

## CostEngineStatus（`fusion.cost.status` result）

| 字段 | 类型 | 说明 |
|------|------|------|
| present | bool | 模组在场（ModList） |
| available | bool | API install（isAvailable） |
| ready | bool | isReady() |
| modId | string | `complexityanalyzer` |
| side | string | 当前侧 |

## 错误码新增

| code | 含义 |
|------|------|
| CA_NOT_READY | CA 在场但分析未完成 |
| ITEM_NOT_FOUND | registry id 无效 |
| UNCALCULABLE | score 哨兵 -1 / 类别 UNCALCULABLE |
| UNOBTAINABLE | score 为 +Infinity |
