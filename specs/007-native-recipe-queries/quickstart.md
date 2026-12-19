# Quickstart: 原生产出配方查询

无 JEI 启动专用服务端后：

```powershell
.\gradlew.bat runServer -PnoJei
```

对 25611 调用 `fusion.recipes.listForResult`，`item=minecraft:crafting_table`，期望非空。再 `fusion.recipes.get`。

客户端未进世界时对 25610 同样调用，期望 `RECIPES_NOT_READY`。

```powershell
.\gradlew.bat test
```
