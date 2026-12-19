# Research: 原生物品查询

## Decision: 默认数据源改为 `BuiltInRegistries.ITEM`

- **Rationale**: 注册表在客户端与专用服务端都存在；JEI 物品列表是客户端浏览视图，不能作为专用服务端门闩。
- **Alternatives considered**: 继续 JEI 门闩；服务端另做磁盘 datapack 解析。后者无法反映运行时注册结果。

## Decision: 标签绑定作为 get / tag 过滤的就绪条件

- **Rationale**: 未绑定标签时 get 会返回空 tags，违反“禁止空成功冒充真实数据”。
- **Alternatives considered**: 未绑定时返回空 tags。拒绝，因调用方无法区分“无标签”与“尚未就绪”。

## Decision: 双端游戏线程调度

- **Rationale**: constitution 要求访问游戏状态时切到合适线程。客户端用主线程；专用服务端用当前 `MinecraftServer` 线程。
- **Alternatives considered**: HTTP 线程直接读注册表。实现简单，但与既有 JEI 查询的线程模型不一致，且标签/翻译可能不安全。

## Decision: 图标错误码改为 `CLIENT_RENDER_UNAVAILABLE`

- **Rationale**: 图标需要客户端 OpenGL，与 JEI 无关。
- **Alternatives considered**: 继续复用 `JEI_UNAVAILABLE`。会误导“安装 JEI 即可在专用服出图”。

## Decision: 本切片配方仍走 JEI

- **Rationale**: 配方索引、重载与专用服务端 RecipeManager 更复杂，单独立 007。
- **Alternatives considered**: 物品与配方同一 feature。会把两个独立验收面绑在一起。
