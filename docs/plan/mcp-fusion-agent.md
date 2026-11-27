# MCFusionAgent — 可行性与架构计划（v0.3）

> 状态：**方案已确认，可进入 P0 骨架初始化；功能尚未实现。**
>
> 参考项目：`../MCFloatingBackpack`（NeoForge 1.21.1 / MDG）
> 目标环境：Minecraft **1.21.1** + NeoForge **`21.1.251+`**
> 可选共存：[MCPFabric](https://modrinth.com/mod/mcpfabric) · [JEI](https://modrinth.com/mod/jei) · [Complexity Analyzer](https://modrinth.com/mod/complexity-analyzer)
>
> 模组坐标：`mod_id=mcfusionagent` · `group=pnnh.mcfusionagent` · 许可证 **AGPL-3.0-or-later**

---

## 0. 已确认决策

| # | 决策 |
|---|------|
| 1 | 模组 id / 许可：`mcfusionagent` + AGPL-3.0-or-later |
| 2 | MCPFabric：**optional**；与本模组 **零运行时 Java 依赖**（不挂其 `router()`） |
| 3 | MCP 暴露：第一期正式采用 **双 MCP server**；不 JiJ / 不 fork MCPFabric |
| 4 | 专用服务端无 JEI：**JEI 相关工具直接 `unavailable`**（不做 CA 配方降级） |
| 5 | JEI 第一期配方：**仅「物品作为产出」** |
| 6 | 成本第一期：仅 **score + tier** |
| 7 | MCPFabric：版本**范围**，限 **MC 1.21.1 + NeoForge** 构建（文档/推荐用，非硬依赖） |
| 8 | 第一期含物品 **分类**：以 item **tags** 为主，辅以 mod / creative tabs |
| 9 | Bridge 默认端口 **`25610`**；发现文件 **`~/.mcfusionagent/bridge.json`** |
| 10 | **`tags` 仅在 `get` 返回**；`list` 不含全量 tags（可保留 `tag=` 过滤） |
| 11 | 伴生 MCP server：第一期 **仅仓库内本地跑**，不发布 npm |

---

## 1. 项目定位

**本模组自带 MCP 查询栈**（嵌入式 HTTP bridge + 仓库内伴生 Node MCP server），向 AI 暴露整合包向的物品 / 配方 / 成本查询。

- **不**重做移动、采矿、世界编辑等控制面——由可选的 MCPFabric 提供。
- 差异化依赖 **JEI** 与 **Complexity Analyzer**（软依赖）；二者皆无时，本模组几乎不提供可用查询工具（仅 `fusion_get_status`）。
- 与 MCPFabric **并列共存**，互不替换、互不依赖才能工作。
- 「与仅装 MCPFabric 能力等价」指：**不抢、不替换官方控制面**；不是在本模组内嵌官方能力。

---

## 2. 可行性总评

| 需求 | 结论 | 难度 |
|------|------|------|
| 保留 MCPFabric 完整能力（若已安装） | **可行** | 低：零侵入，官方 server 原样使用 |
| 无 MCPFabric 时仍提供扩展查询 MCP | **可行** | 中：自建 bridge + 伴生 server |
| JEI：分页物品、产出配方、分类/标签 | **可行（客户端）** | 中高 |
| Complexity Analyzer：score + tier | **可行** | 低～中 |

---

## 3. 上游约束（摘要）

### 3.1 MCPFabric（可选共存，非底座）

- 官方栈：`mcpfabric-mcp-server` ↔ 模组内 bridge（默认约 `25599`）。
- 虽有 `McpFabric.router().register(...)`，**本方案主路径不使用**（见 §4）。
- 版本：文档写明已验证的 1.21.1 NeoForge 区间；开发可用 `localRuntime` 钉一版做共存测试。

### 3.2 Complexity Analyzer（可选）

- `items().getComplexity` / `getCategory` 覆盖第一期 score + tier。
- 未 `isReady()` 时返回结构化未就绪，禁止把 `-1` 当成真实成本。
- `modId = complexityanalyzer`，`type = optional`，`ordering = AFTER`。

### 3.3 JEI（可选，客户端）

- 查询走 JEI Runtime。
- 专用服务端无 Runtime → JEI 工具统一 `unavailable`。

---

## 4. 架构方案

### 4.1 为什么「挂 MCPFabric」省不下「一个 MCP Server」

MCPFabric 分两层：

1. **游戏内 HTTP bridge**（端口、token、`RpcRouter`）
2. **Node 侧 `mcpfabric-mcp-server`**（`tools.ts` 静态目录 → AI 客户端真正看到的 tools）

仅在 Java 侧 `router().register(...)` 只能共用 bridge，**不会**让 Claude/Cursor 自动发现新 tool；`run_script` 也有 catalogue 白名单。

因此：

| 目标 | 仅注册到 MCPFabric 能否做到 |
|------|------------------------------|
| 少开一个游戏内端口 | 能 |
| AI 客户端只配一个 MCP Server URL | **不能**（除非改/包一层官方 TS server，或上游动态发现） |

**不采用** JiJ / 源码内嵌 MCPFabric：用户已安装时易双 bridge / 双模组冲突，且背上控制面维护责任；与「查询模组」定位不符。

### 4.2 主线：自有 Bridge + 伴生 MCP Server（与 MCPFabric 并列）

```
Claude / Cursor
   ├─ mcpfabric-mcp-server          （可选）→ MCPFabric bridge :25599
   └─ mcfusionagent-mcp-server      （本仓库）→ MCFusionAgent bridge :25610
                                                    │
                                    ┌───────────────┴───────────────┐
                                    │ fusion.* RPC                   │
                                    │ capabilities / items / recipes │
                                    │ / cost                         │
                                    └───────────────┬───────────────┘
                                       │                        │
                                  JEI Runtime            ComplexityAnalyzerAPI
                                  (client only)          (server / integrated)
```

| 安装组合 | Claude 侧 | 能力 |
|----------|-----------|------|
| 仅 MCFusionAgent（+JEI/CA） | 只配伴生 server | 仅扩展查询 |
| 仅 MCPFabric | 只配官方 server | 仅官方控制/观察 |
| 两者都有 | **两个 server 都配** | 并集 |
| 无 JEI 且无 CA | 伴生 server 几乎只有 status | 查询工具 `unavailable` |

要点：

1. 默认端口 **`25610`**；发现文件 **`~/.mcfusionagent/bridge.json`**（含 url、token）；避免与 MCPFabric 冲突。
2. 协议可仿 MCPFabric（`POST /rpc`、`GET /health`、bearer、loopback）；**不**依赖 MCPFabric Java API。
3. 第一期伴生 server **仅仓库内**构建运行（如 `cd mcp-server && npm ci && npm run build && node dist/index.js`），不发 npm。
4. 文档**推荐**同时安装 MCPFabric（操作面）+ 本模组（知识面）；属产品推荐，非硬依赖。

### 4.3 远期可选：Unified 包装（非第一期）

若用户配置双 server 成为痛点，可另做 **Unified 模式**：伴生 server 超集「官方工具目录 + fusion 工具」，用户只配一个入口。代价是与上游 catalogue 持续对齐。  
那是**产品包装层**，不是模组加载层；**不**通过 JiJ MCPFabric 实现。第一期不做。

### 4.4 模组内部分层（拟）

```
pnnh.mcfusionagent/
  MCFusionAgent.java
  bridge/                         # 自有 HTTP bridge + RpcRouter
    HttpBridgeServer.java
    RpcRouter.java
    DiscoveryFile.java            # ~/.mcfusionagent/bridge.json
  rpc/
    CapabilitiesHandler.java
    ItemHandlers.java             # JEI 门控
    RecipeHandlers.java           # JEI 门控；仅产出
    CostHandlers.java             # CA 门控；score + tier
  compat/
    jei/
    complexity/
    mcpfabric/                    # 可选：仅探测/文档，不参与 RPC
  query/
    ItemPage.java
    ItemMeta.java
    RecipeDto.java
    CostDto.java
mcp-server/                       # 仓库内伴生 MCP server（第一期不发 npm）
```

依赖（`neoforge.mods.toml`）：

| modId | type | side | 说明 |
|-------|------|------|------|
| `mcpfabric` | optional | BOTH | 共存推荐；不参与本 bridge |
| `jei` | optional | CLIENT | 物品列表 / 产出配方 / get 时的 tags |
| `complexityanalyzer` | optional | BOTH | score + tier |

构建对齐 FloatingBackpack：MDG、Java 21、MC 1.21.1、NeoForge `21.1.251`、Parchment；可选依赖 `compileOnly` + 开发 `localRuntime`。

---

## 5. 第一期 MCP 工具范围

命名：`fusion.*` RPC ↔ `fusion_*` tools。

### 5.1 始终可用

| Tool | RPC | 说明 |
|------|-----|------|
| `fusion_get_status` | `fusion.capabilities` | 版本、side、bridge、JEI/CA/MCPFabric 是否在场、各工具组可用性 |

### 5.2 物品与分类（JEI 门控）

| Tool | RPC | 说明 |
|------|-----|------|
| `fusion_list_items` | `fusion.items.list` | 分页；`query` / `namespace` / `tag` 过滤；`page` / `pageSize`（默认 ≤64，硬顶 256）。**返回不含全量 tags**（可含 id、displayName、modId） |
| `fusion_get_item` | `fusion.items.get` | 单物品详情；**含完整 `tags`**、mod、creative tabs 等 |

分类字段（`get` 必做）：

| 字段 | 用途 |
|------|------|
| `id` | 稳定主键 |
| `displayName` | 显示名 |
| `modId` / `modName` | 按模组粗分类 |
| `tags` | 整合包主分类信号（仅 get） |
| `creativeTabs` | 创造栏分类（可得时） |

物品枚举以 JEI 索引为准；服务端无 JEI → `fusion.items.*` / `fusion.recipes.*` 不可用。

### 5.3 产出配方（JEI 门控）

| Tool | RPC | 说明 |
|------|-----|------|
| `fusion_list_recipes_for` | `fusion.recipes.listForResult` | 某物品作为**产出**的全部配方；含 category |
| `fusion_get_recipe` | `fusion.recipes.get` | 单条详情 |

不做：原料反向查找、流体一期、GUI 坐标还原。

### 5.4 真实成本（CA 门控）

| Tool | RPC | 说明 |
|------|-----|------|
| `fusion_get_cost` | `fusion.cost.get` | `{ item, score, tier, ready, valid?, error? }` |
| `fusion_cost_status` | `fusion.cost.status` | 是否存在、`isReady`、API 版本 |

不做：craft tree、shopping list。

### 5.5 能力矩阵

| 工具组 | 纯客户端+JEI | 单人（JEI+CA） | 专用服务端（无 JEI，有 CA） |
|--------|--------------|----------------|------------------------------|
| status | ✓ | ✓ | ✓ |
| items（list；get+tags） | ✓ | ✓ | **unavailable** |
| recipes（产出） | ✓ | ✓ | **unavailable** |
| cost score+tier | ✗* | ✓ | ✓ |
| MCPFabric 控制面 | 若另装则经官方 server | 同左 | 同左 |

\* 远程联机时成本需**服务端**安装本模组 + CA。

---

## 6. 风险

1. 自建 bridge 相对「挂 router」工程量更大，但换来真正独立与可扩展性。
2. 双 server 配置成本：用 `fusion_` 前缀区分；文档给双 server 示例；远期可选 Unified。
3. JEI Runtime 时机、配方序列化、CA alpha：门控 + 版本表。
4. AGPL：compileOnly、不重打包第三方模组进 jar。
5. 大包 tag 过滤：`list` 支持 `tag=`，避免先拉全量再筛。

---

## 7. 分期

| 阶段 | 内容 | 产出 |
|------|------|------|
| **P0** | FloatingBackpack 裁剪空工程 + AGPL + mods.toml | 可 `runClient` |
| **P1** | 自有 bridge（`:25610`）+ discovery + 仓库内 mcp-server + `fusion_get_status` | 无 MCPFabric 也能 MCP 打通 |
| **P2** | CA：score + tier | 成本查询 |
| **P3** | JEI：分页物品（tags 仅 get）+ 产出配方 | 整合包物品/配方/分类 |
| **P4** | 错误码、版本说明、双 server 配置文档、共存说明 | alpha |

顺序：P1 → P2 → P3。

---

## 8. P0 骨架清单

- 从 FloatingBackpack 拷贝并裁剪：Gradle Wrapper、MDG、`gradle.properties`、`.gitignore`
- `mod_id=mcfusionagent`、AGPL LICENSE、空 `@Mod`、`neoforge.mods.toml`（三角色 optional）
- 目录占位：`bridge/` `rpc/` `compat/jei|complexity|mcpfabric/` `mcp-server/`
- **不**复制背包玩法 / design / specs

---

## 9. 结论

v0.3 定案：**自立 bridge（`:25610`）+ 仓库内伴生 MCP server**；与 MCPFabric 双 server 并列；不 JiJ、不挂 router。差异化在 JEI/CA。第一期：status、物品分页（tags 仅 get）、产出配方、成本 score+tier。

下一步：**P0 骨架初始化**。
