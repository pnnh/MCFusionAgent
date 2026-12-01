# Contract: Item Icons

## RPC fields

`fusion.items.list` / `fusion.items.get` item objects include:

```json
"iconUrl": "http://127.0.0.1:25610/iconscache/minecraft/diamond.png"
```

When icons disabled or no base URL: omit `iconUrl` or set null（实现选择：omit）。

## `GET /iconscache/{namespace}/{path}.png`

- Auth: `Authorization: Bearer` **or** `?token=`
- 200: `Content-Type: image/png`
- 401: unauthorized
- 404: unknown item / bad path
- 503: dedicated server / client GL unavailable / icons disabled
- 500: render failure

## Capabilities

```json
"tools": {
  "icons": { "available": true }
}
```

Dedicated server: `"available": false, "error": "JEI_UNAVAILABLE"`（图标需客户端；复用该码表示非 client 渲染环境）。
