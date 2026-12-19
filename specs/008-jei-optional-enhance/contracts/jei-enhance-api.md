# Contract: JEI Enhance

## `fusion.jei.recipes.listForResult`
params: `item`

仅客户端 JEI Runtime 就绪。返回 JEI 视图配方列表。不替换 `fusion.recipes.*`。

## `fusion.jei.status`
返回 JEI 是否在场、Runtime 是否就绪。

错误：`JEI_UNAVAILABLE` / `JEI_NOT_READY` / `ITEM_NOT_FOUND`
