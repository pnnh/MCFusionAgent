# Data Model: HTTP 桥接与能力探测

## BridgeSettings / BridgeConfig

| 字段 | 类型 | 说明 |
|------|------|------|
| enabled | bool | 默认 `true`；false 时不 bind |
| port | int | 客户端默认 `25610`；专用服务端默认 `25611` |
| bindAddress | string | 默认 `127.0.0.1`（仅 loopback） |
| writeDiscoveryFile | bool | 默认 `false` |
| discoveryFile | path | 侧分默认，见 discovery 契约 |
| authToken | string | 空=每次启动随机并 INFO 打日志；非空=固定 Bearer |

来源：`config/mcfusionagent-client.toml`（CLIENT / 单人）或 `config/mcfusionagent-server.toml`（专用服务端）。  
系统属性 `mcfusionagent.bridge.port` / `mcfusionagent.bridge.bind` 仅供单测与紧急覆盖。

**校验**: port ∈ [1, 65535]；bind 仅允许 `127.0.0.1` / `localhost` / `::1`。

## DiscoveryDocument

可选；见 [contracts/discovery-file.md](contracts/discovery-file.md)。

## CapabilityReport

`fusion.capabilities` / `fusion_get_status` 的 `result` 载荷。

| 字段 | 类型 | 说明 |
|------|------|------|
| modId | string | `mcfusionagent` |
| modVersion | string | |
| side | string | `CLIENT` \| `SERVER` |
| bridge | object | `{ listening: bool, port: int, bind: string }` |
| mods | object | `{ jei: bool, complexityanalyzer: bool, mcpfabric: bool }` |
| tools | object | status / items / recipes / cost 可用性 |

## AuthToken

不透明字符串。比较时使用常量时间或等价安全比较（若实现提供）。配置固定值或会话随机值均可。

## 状态转换：BridgeLifecycle

```text
STOPPED --enabled=false-------> STOPPED   (INFO，不 bind)
STOPPED --bind成功------------> LISTENING (可选写发现文件；写失败仅 WARN)
STOPPED --bind失败------------> STOPPED   (ERROR + 待投递聊天提醒，游戏继续)
LISTENING --stop--------------> STOPPED   (关 HttpServer；若写过则删发现文件)
LISTENING --start-------------> LISTENING (幂等 no-op)
```

进程模型：

- **单人（同一 JVM）**：只读客户端配置，ClientSetup 启动一次；ServerStarting 不再二次启动。
- **专用服务端进程**：读服务端配置，ServerStarting 启动（默认端口 25611）。
- **本机另开客户端连专用服**：客户端进程另起一条桥（默认 25610）。
