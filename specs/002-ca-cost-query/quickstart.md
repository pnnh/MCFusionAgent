# Quickstart: CA 成本查询

## 前提

- 001 桥接可用（专用服默认 `25611`，客户端/单人默认 `25610`）
- 开发运行带 CA：`localRuntime`（默认）`./gradlew runServer`
- Token：在 `config/mcfusionagent-server.toml` 设 `bridge.authToken`，或从 `latest.log` 复制会话 token
- 等待日志出现 CA 分析完成（或轮询 `fusion.cost.status` 至 `ready=true`）

## 步骤

```bash
TOKEN='你的令牌'
PORT=25611   # runServer；单人/客户端改 25610

curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.cost.status","params":{},"id":1}' http://127.0.0.1:$PORT/rpc

curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.cost.get","params":{"item":"minecraft:diamond"},"id":2}' \
  http://127.0.0.1:$PORT/rpc

curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.capabilities","params":{},"id":3}' http://127.0.0.1:$PORT/rpc
```

**期望（CA 就绪）**: status `ready=true`；get 含有限 `score` 与 `tier`；capabilities `tools.cost.available=true`。

**期望（无 CA）**: `CA_UNAVAILABLE`；`tools.cost.available=false`。

## 单测

```bash
./gradlew test
```
