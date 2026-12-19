# Quickstart: 原生物品查询

## 前置

- 构建本模组；验证时可 `-PnoJei`。
- 鉴权 token 见 `latest.log` 或配置。

## 专用服务端

```powershell
.\gradlew.bat runServer -PnoJei
```

就绪后：

```powershell
curl -H "Authorization: Bearer TOKEN" -H "Content-Type: application/json" `
  -d "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"fusion.capabilities\",\"params\":{}}" `
  http://127.0.0.1:25611/rpc
```

期望：`tools.items.available=true`。

```powershell
curl -H "Authorization: Bearer TOKEN" -H "Content-Type: application/json" `
  -d "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"fusion.items.get\",\"params\":{\"item\":\"minecraft:diamond\"}}" `
  http://127.0.0.1:25611/rpc
```

期望：返回 diamond 详情。图标 GET 返回 `CLIENT_RENDER_UNAVAILABLE`。

## 客户端

`.\gradlew.bat runClient -PnoJei`，进世界后对 `25610` 做同样的 list/get。

## 单测

```powershell
.\gradlew.bat test
```
