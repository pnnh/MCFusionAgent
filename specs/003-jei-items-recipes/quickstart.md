# Quickstart: JEI 物品/配方

```bash
# 有存档时可自动进世界（JEI Runtime 需进世界后才 ready）
./gradlew runClient -PquickPlayWorld="New World"

TOKEN='你的令牌'   # mcfusionagent-client.toml 的 bridge.authToken，或 latest.log 会话 token
PORT=25610

curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.items.list","params":{"query":"diamond","pageSize":10},"id":1}' http://127.0.0.1:$PORT/rpc
curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.items.get","params":{"item":"minecraft:diamond"},"id":2}' http://127.0.0.1:$PORT/rpc
curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.recipes.listForResult","params":{"item":"minecraft:stick"},"id":3}' http://127.0.0.1:$PORT/rpc
curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"method":"fusion.recipes.get","params":{"item":"minecraft:stick","recipeId":"minecraft:stick"},"id":4}' http://127.0.0.1:$PORT/rpc
```

标题画面（未进世界）返回 `JEI_NOT_READY`；专用服务端返回 `JEI_UNAVAILABLE`。
