# 与 MCPFabric 共存说明

## 结论（先读这个）

- **MCFusionAgent 不依赖 MCPFabric**，也不 fork / 嵌入其代码。
- 只用本模组即可做：本机 HTTP + MCP 查询（status、原生物品/产出配方；Complexity Analyzer 的 score+tier 仍需安装 CA）。
- 若你需要 MCPFabric 自己的控制/观察能力，请**另行安装** MCPFabric；二者可同时装，互不替代。

## 端口

| 模组 | 常见默认端口 | 说明 |
|------|--------------|------|
| MCFusionAgent 客户端 | **25610** | `mcfusionagent-client.toml` |
| MCFusionAgent 专用服 | **25611** | `mcfusionagent-server.toml` |
| MCPFabric bridge | **25599**（以其文档为准） | 与本模组错开 |

同机多进程时请确认没有人为改成同一端口。

## 能力边界

| 需求 | 建议 |
|------|------|
| 物品列表 / 产出配方 | 只装本模组即可（25610 与 25611） |
| 成本 score+tier | 装本模组 + Complexity Analyzer |
| JEI 分类增强 | 客户端另装 JEI |
| MCPFabric 提供的玩法/控制面 | 另装 MCPFabric，按其文档连接 |
| 伴生 Node MCP server | **非**本模组第一期交付；本模组 Java 直连端口即可 |

`fusion.capabilities` 中的 `mods.mcpfabric` 仅表示**是否探测到** MCPFabric 在场，不改变本桥接启停逻辑。

## 安装组合示例

1. **仅 MCFusionAgent**：health / capabilities、原生物品与产出配方；CA 成本与 JEI 增强返回错误码。  
2. **MCFusionAgent + CA**：另可查 score+tier。  
3. **上述 + 客户端 JEI**：可额外调用 JEI 增强接口。  
3. **上述 + MCPFabric**：两套服务并存；工具分别连各自端口。

## 不要做的事

- 不要假设本模组会挂到 MCPFabric 的 `router()`。  
- 不要共用发现文件路径或强行共用 token。  
- 不要把 MCPFabric 的安装当作本模组的前置条件写进整合包说明。
