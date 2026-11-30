# Contract: MCP Status（最小同进程入口）

**Path**: 发现文件 `mcpPath`（默认 `/mcp`）  
**Auth（已定）**: 优先 `Authorization: Bearer <token>`；亦接受 query `?token=`（便于不便设 header 的客户端）。二者任一匹配即可。

## 本 feature 必须支持的能力

1. **initialize** → 返回 serverInfo（name=`mcfusionagent`，version=模组版本）与 `capabilities.tools=true`
2. **tools/list** → 至少一项：

| name | description |
|------|-------------|
| `fusion_get_status` | 与 `fusion.capabilities` 同源的能力探测 |

3. **tools/call** `fusion_get_status` → `content` 中含 JSON 文本，对象形状与 [http-api.md](http-api.md) 的 `result` 一致（可由 handler 共用）。

## 非目标

- 完整 MCP 规格边角（resources、prompts、sessions 恢复等）
- stdio 传输
- 官方 Java SDK / Servlet 容器

## 验收

可用支持 Streamable HTTP / SSE 的 MCP 客户端，或用脚本按实现选定的消息格式完成 list + call；至少保证与 `CapabilitiesHandler` 返回字段一致。
