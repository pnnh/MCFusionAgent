# Quickstart: JEI 可选增强

1. `-PnoJei` 启动客户端：`fusion.recipes.listForResult` 成功；`fusion.jei.recipes.listForResult` 返回 `JEI_UNAVAILABLE`。
2. 默认安装 JEI 进世界：后者成功，且 `fusion.recipes.*` 的 id 仍为原生配方 id。
3. 专用服务端：增强接口返回 `JEI_UNAVAILABLE`。
