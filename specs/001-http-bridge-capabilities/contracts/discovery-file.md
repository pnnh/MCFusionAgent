# Contract: Discovery File（可选）

发现文件**默认关闭**（`bridge.writeDiscoveryFile = false`）。本模组不依赖伴生 Node；外部工具应优先使用配置中的端口 + `authToken`（或启动日志中的会话 token）直连。

## 默认路径（仅当开启写入时）

| 侧 | 配置文件 | 默认 `discoveryFile` |
|----|----------|----------------------|
| 客户端 / 单人 | `mcfusionagent-client.toml` | `~/.mcfusionagent/bridge-client.json` |
| 专用服务端 | `mcfusionagent-server.toml` | `~/.mcfusionagent/bridge-server.json` |

路径可配置；`~` 展开为用户主目录。同机双进程请保持路径不同，避免互相覆盖。

**Encoding**: UTF-8 JSON，无 BOM。

## 存在性

| 条件 | 文件 |
|------|------|
| `writeDiscoveryFile=false` | 不写、不删约定路径上的旧文件（由用户自行清理） |
| LISTENING 且开启写入且写成功 | 必须存在且内容有效 |
| LISTENING 且开启写入但写失败 | 桥接仍保持 LISTENING；日志 WARN |
| STOPPED / 绑定失败 | 若本进程曾成功写过文件则删除；否则无文件 |

## Schema

```json
{
  "url": "http://127.0.0.1:25610",
  "rpcPath": "/rpc",
  "healthPath": "/health",
  "mcpPath": "/mcp",
  "token": "<opaque>",
  "modId": "mcfusionagent",
  "modVersion": "0.1.0",
  "pid": 12345,
  "startedAt": "2026-11-30T06:00:00Z"
}
```

外部客户端约定（发现开启时）：

1. 读文件 → 取 `url` + `token`
2. `GET {url}{healthPath}` 探活
3. `POST {url}{rpcPath}` 带 Bearer 调 `fusion.capabilities`
4. （可选）连 `{url}{mcpPath}` 做 MCP

无发现文件时：用 toml 中的 `port` / `authToken`（或 latest.log 中打印的会话 token）拼 `http://127.0.0.1:<port>`。

## 权限

若 OS 支持，写入后尝试将文件权限限制为仅当前用户可读（如 POSIX `rw-------`）。失败不阻止启动，记 WARN。
