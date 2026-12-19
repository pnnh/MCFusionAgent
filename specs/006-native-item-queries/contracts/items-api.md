# Contract: Native Items

## `fusion.items.list`

params: `query?`, `namespace?`, `tag?`, `page?`（0-based，默认 0）, `pageSize?`（默认 64，最大 256）

每项含 `id`、`displayName`、`modId`；图标开启时含 `iconUrl`。

数据源：物品注册表。不要求 JEI。

## `fusion.items.get`

params: `item`（registry id）

详情另含 `modName`、`tags`、`creativeTabs`；图标开启时含 `iconUrl`。

## 错误

| 码 | 何时 |
|----|------|
| `GAME_NOT_READY` | 游戏实例尚不可调度，或标签尚未绑定 |
| `ITEM_NOT_FOUND` | 非法或未知物品 id |
| `INVALID_REQUEST` | 缺 `params.item` 等 |

图标见 005；专用服务端图标错误改为 `CLIENT_RENDER_UNAVAILABLE`。
