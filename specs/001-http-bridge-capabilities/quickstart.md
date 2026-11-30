# Quickstart: HTTP 桥接与能力探测

## 前提

- 已 `./gradlew compileJava` 成功
- 客户端默认 **25610**、专用服务端默认 **25611**（见 `config/mcfusionagent-*.toml`）
- 无需 Node、无需 MCPFabric；发现文件默认关闭

## 鉴权

1. 在 `config/mcfusionagent-client.toml` 或 `mcfusionagent-server.toml` 设置 `bridge.authToken = "..."`，或  
2. 启动后在 `latest.log` 查找 `MCFusionAgent bridge auth token (session): ...`

```bash
TOKEN='你的令牌'
```

## A. 专用服务端探活（默认端口 25611）

```bash
./gradlew runServer
```

另开终端：

```bash
curl -sS "http://127.0.0.1:25611/health"

curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.capabilities","params":{},"id":1}' \
  "http://127.0.0.1:25611/rpc"
```

**期望**: `/health` → `"ok": true`；capabilities 中 `bridge.listening=true`。  
绑定失败时：游戏仍启动，`latest.log` 有 ERROR，进服聊天有一条提醒。

可选发现文件：在 server toml 设 `writeDiscoveryFile = true` 后才会写 `~/.mcfusionagent/bridge-server.json`。

## B. 客户端 / 单人（默认端口 25610）

```bash
./gradlew runClient
# 或 ./gradlew runClient -PquickPlayWorld="New World"
```

```bash
curl -sS "http://127.0.0.1:25610/health"
curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.capabilities","params":{},"id":1}' \
  "http://127.0.0.1:25610/rpc"
```

单人整合服只监听客户端端口（25610），不会再开 25611。

## C. 鉴权负向

```bash
curl -sS -o /dev/null -w "%{http_code}\n" \
  -H "Authorization: Bearer wrong" -H "Content-Type: application/json" \
  -d '{"method":"fusion.capabilities","id":1}' \
  "http://127.0.0.1:25610/rpc"
```

期望：`401`。

## D. 单测

```bash
./gradlew test
```

## E. MCP

对 `/mcp` 做 `tools/list` 与 `fusion_get_status`；语义与 `/rpc` capabilities 一致。

## 端口覆盖

优先改 toml 中的 `bridge.port`。紧急覆盖（测试）：

```bash
./gradlew runServer -Dmcfusionagent.bridge.port=25612
```
