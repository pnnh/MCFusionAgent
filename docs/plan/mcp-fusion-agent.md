# MCFusionAgent — 可行性与架构计划（v0.5）

> 状态：**P0–P4 与 005–008 已交付**。默认物品/配方查询走原生注册表与 RecipeManager；JEI 为可选客户端增强。用户文档见 [`docs/README.md`](../README.md)。
>
> 参考项目：`../MCFloatingBackpack`（NeoForge 1.21.1 / MDG）
> 目标环境：Minecraft **1.21.1** + NeoForge **`21.1.251+`**
> 可选共存（互不依赖）：[MCPFabric](https://modrinth.com/mod/mcpfabric) · [JEI](https://modrinth.com/mod/jei) · [Complexity Analyzer](https://modrinth.com/mod/complexity-analyzer)
>
> 模组坐标：`mod_id=mcfusionagent` · `group=pnnh.mcfusionagent` · 许可证 **AGPL-3.0-or-later**

---

## 0. 已确认决策

| # | 决策 |
|---|------|
| 1 | 模组 id / 许可：`mcfusionagent` + AGPL-3.0-or-later |
| 2 | **与 MCPFabric 完全独立**：零 Java 依赖、不 fork、不 JiJ、不挂其 `router()`；可共存，但各自独立安装 |
| 3 | **对外接口**：模组内 Java **直接监听独立端口**，同时提供 **普通 HTTP API** 与 **MCP**（同进程）；**不要求**伴生 Node MCP server |
| 4 | 物品/产出配方默认走原生注册表与 RecipeManager；专用服务端不要求 JEI。显式 JEI 增强在无 Runtime 时返回错误码 |
| 5 | JEI 第一期配方：**仅「物品作为产出」** |
| 6 | 成本第一期：仅 **score + tier** |
| 7 | MCPFabric：仅文档提及可共存；**非**本模组依赖、**非**安装前提 |
| 8 | 第一期含物品 **分类**：以 item **tags** 为主，辅以 mod / creative tabs |
| 9 | 默认端口：**客户端 `25610`**、**专用服务端 `25611`**（toml 可改）；单人同 JVM 只听客户端端口；发现文件**默认关闭**（可选侧分路径） |
| 10 | **`tags` 仅在 `get` 返回**；`list` 不含全量 tags（可保留 `tag=` 过滤） |
| 11 | JEI / Complexity Analyzer 均为 **optional**。未装 CA 时成本不可用。未装 JEI 时原生查询仍可用，仅 JEI 增强返回错误码 |
| 12 | 伴生 Node MCP server：**不做第一期交付物**（若日后客户端仅支持 stdio，再按需加薄适配层） |

---

## 1. 项目定位

**MCFusionAgent** 是独立的 Minecraft / NeoForge 模组：在游戏内启动 HTTP 服务，允许**游戏外部**以 **普通 HTTP** 或 **MCP** 读写游戏相关数据。

- **第一期**：只做查询面——暴露 JEI 与 Complexity Analyzer 的列表 / 单物品 / 产出配方 / 复杂度（score + tier）。
- **长期**：同一套端口与协议可扩展到修改类能力；第一期不做写入。
- **JEI / CA**：软依赖。未安装则不提供对应功能，调用返回结构化错误码（非静默空结果）。
- **MCPFabric**：历史讨论过 fork 或依赖，**均已否决**。本模组与之**无任何依赖关系**；用户可单独安装本模组。若需要 MCPFabric 的控制/观察能力，须**自行另装** MCPFabric，二者可共存。

---

## 2. 可行性总评

| 需求 | 结论 | 难度 |
|------|------|------|
| 模组内 Java 监听端口提供 HTTP | **可行** | 低～中：嵌入式 HTTP（如 JDK `HttpServer` / 轻量库） |
| 同进程提供 MCP（Streamable HTTP 等） | **可行** | 中：官方 [MCP Java SDK](https://github.com/modelcontextprotocol/java-sdk) 支持 Servlet / Streamable HTTP |
| 无伴生 Node 仍可被 Cursor/Claude 等连接 | **可行** | 取决于客户端是否支持 HTTP MCP；stdio-only 客户端为远期可选薄适配 |
| JEI：分页物品、产出配方、分类/标签 | **可行（客户端）** | 中高 |
| Complexity Analyzer：score + tier | **可行** | 低～中 |
| 与 MCPFabric 共存且互不依赖 | **可行** | 低：独立端口与发现文件 |

---

## 3. 上游约束（摘要）

### 3.1 MCPFabric（可选共存，非底座、非依赖）

- 官方栈：`mcpfabric-mcp-server` ↔ 模组内 bridge（默认约 `25599`）。
- **本模组不调用**其 Java API，不共用其 bridge，不要求用户安装。
- 安装检测仅用于 `fusion.capabilities` / 状态说明（「是否另装了 MCPFabric」），不影响本服务启停。

### 3.2 Complexity Analyzer（可选）

- `items().getComplexity` / `getCategory` 覆盖第一期 score + tier。
- 未 `isReady()` 时返回结构化未就绪 / 错误码，禁止把 `-1` 当成真实成本。
- `modId = complexityanalyzer`，`type = optional`，`ordering = AFTER`。

### 3.3 JEI（可选，客户端）

- 查询走 JEI Runtime。
- 专用服务端无 Runtime → JEI 相关 HTTP/MCP 调用统一错误码（如 `JEI_UNAVAILABLE`）。

---

## 4. 架构方案

### 4.1 为何不依赖 / 不 fork MCPFabric（已否决路径）

曾评估：fork MCPFabric，或 `compileOnly`/运行时挂其 `router()`。均否决，原因：

| 路径 | 问题 |
|------|------|
| 依赖 / 挂 `router()` | 绑定其版本与生命周期；无 MCPFabric 时本模组不可用——与「独立下载安装」冲突 |
| Fork / JiJ 内嵌 | 双 bridge / 双模组冲突风险；背上控制面维护；定位偏离「查询模组」 |
| 仅挂 router 仍要配官方 Node server | 扩展 tool 仍无法自动进入 AI 客户端目录 |

**结论**：本模组自立端口与协议；与 MCPFabric **并列可选共存**，零耦合。

### 4.2 主线：模组内 Java 直连端口（HTTP + MCP，无强制 Node）

**不必**有伴生 Node MCP server。MCPFabric 采用「Java bridge + Node MCP」是因为它工具面大、且当时生态以 stdio Node server 为主；本模组第一期工具少，可直接在 Java 侧监听端口。

```
游戏外客户端（脚本 / AI / 自建工具）
   ├─ 普通 HTTP API     ──┐
   └─ MCP（HTTP 传输）  ──┼──► MCFusionAgent :25610/:25611（模组内同一 Java 进程，分端默认端口）
                          │         │
                          │    ┌────┴────┐
                          │    │ handlers │  fusion.* / REST 资源
                          │    └────┬────┘
                          │         ├─► JEI Runtime（optional，client）
                          │         └─► ComplexityAnalyzerAPI（optional）
                          │
（可选，非第一期）stdio 薄适配进程 → 转发到上述 HTTP
```

| 安装组合 | 外部怎么用 | 能力 |
|----------|------------|------|
| 仅 MCFusionAgent + JEI/CA | 配本模组 HTTP 或 MCP URL | 扩展查询 |
| 仅 MCFusionAgent，无 JEI/CA | 同上；查询类调用返回错误码 | 仅 status / capabilities |
| 另装 MCPFabric | **另配**官方 MCP server（若需要其控制面） | 两套服务独立，能力并集 |
| 仅 MCPFabric | 与本模组无关 | 仅官方控制/观察 |

要点：

1. 默认端口客户端 **`25610`** / 专用服务端 **`25611`**；发现文件默认关闭（可选）；与 MCPFabric `:25599` 错开。
2. **普通 HTTP 为一等公民**：列表/详情/配方/成本均有稳定 REST 或 JSON-RPC 形态，脚本与非 MCP 客户端可直接调用。
3. **MCP 同进程提供**：优先 Streamable HTTP（或当时客户端普遍支持的 HTTP MCP 传输）；工具名仍可用 `fusion_*`。实现可选官方 MCP Java SDK，或自研薄 MCP 层挂在同一 router 上。
4. **不**发布、**不**要求仓库内 Node `mcp-server` 作为第一期必备；若某 AI 客户端只支持 stdio，再另加可选薄适配（非阻塞主路径）。
5. 协议细节（鉴权 bearer、loopback 默认、`/health`）可参考业界常见做法，**不**依赖 MCPFabric 源码或 API。

### 4.3 伴生 Node：何时才需要（非第一期）

仅当出现以下情况再评估：

- 目标 AI 客户端**只**支持 stdio MCP，且不便配 HTTP MCP URL；
- 希望把工具目录/校验逻辑放在 TS 侧做热更新而不改 jar。

即使届时增加，也只是 **HTTP → stdio 的薄适配**，不是架构底座。第一期不做 Unified「包装 MCPFabric 工具目录」之类产品层。

### 4.4 模组内部分层（拟）

```
pnnh.mcfusionagent/
  MCFusionAgent.java
  bridge/                         # 嵌入式 HTTP（+ 同端口 MCP 传输）
    HttpApiServer.java
    RpcRouter.java                # 普通 HTTP / JSON-RPC 与 MCP tools 共用
    DiscoveryFile.java            # 可选侧分 discovery JSON（默认不写）
    config/BridgeModConfig.java   # client/server toml
    McpTransport.java             # 可选：Streamable HTTP MCP 挂载
  rpc/
    CapabilitiesHandler.java
    ItemHandlers.java             # JEI 门控 → 错误码
    RecipeHandlers.java           # JEI 门控；仅产出
    CostHandlers.java             # CA 门控；score + tier
  compat/
    jei/
    complexity/
    mcpfabric/                    # 仅可选探测（status），不参与业务 RPC
  query/
    ItemPage.java
    ItemMeta.java
    RecipeDto.java
    CostDto.java
```

依赖（`neoforge.mods.toml`）：

| modId | type | side | 说明 |
|-------|------|------|------|
| `jei` | optional | CLIENT | 物品列表 / 产出配方 / get 时的 tags |
| `complexityanalyzer` | optional | BOTH | score + tier |
| `mcpfabric` | optional | BOTH | **仅**共存探测；无业务耦合；可省略声明，按探测实现需要决定 |

构建对齐 FloatingBackpack：MDG、Java 21、MC 1.21.1、NeoForge `21.1.251`、Parchment；JEI/CA 用 `compileOnly` + 开发 `localRuntime`。**不要**把 MCPFabric 当运行时依赖引入。

---

## 5. 第一期能力范围（HTTP + MCP 同源）

命名约定：HTTP/RPC 用 `fusion.*`；MCP tools 用 `fusion_*`。二者调用同一 handler。

### 5.1 始终可用

| MCP Tool | RPC / HTTP | 说明 |
|----------|------------|------|
| `fusion_get_status` | `fusion.capabilities` | 版本、side、端口、JEI/CA/（探测到的）MCPFabric 是否在场、各能力可用性 |

### 5.2 物品与分类（JEI 门控）

| MCP Tool | RPC / HTTP | 说明 |
|----------|------------|------|
| `fusion_list_items` | `fusion.items.list` | 分页；`query` / `namespace` / `tag` 过滤；`page` / `pageSize`（默认 ≤64，硬顶 256）。**返回不含全量 tags** |
| `fusion_get_item` | `fusion.items.get` | 单物品详情；**含完整 `tags`**、mod、creative tabs 等 |

未装 JEI / 无 Runtime：上述调用返回错误码（如 `JEI_UNAVAILABLE`），而非空列表冒充成功。

分类字段（`get` 必做）：

| 字段 | 用途 |
|------|------|
| `id` | 稳定主键 |
| `displayName` | 显示名 |
| `modId` / `modName` | 按模组粗分类 |
| `tags` | 整合包主分类信号（仅 get） |
| `creativeTabs` | 创造栏分类（可得时） |

### 5.3 产出配方（JEI 门控）

| MCP Tool | RPC / HTTP | 说明 |
|----------|------------|------|
| `fusion_list_recipes_for` | `fusion.recipes.listForResult` | 某物品作为**产出**的全部配方；含 category |
| `fusion_get_recipe` | `fusion.recipes.get` | 单条详情 |

不做：原料反向查找、流体一期、GUI 坐标还原。

### 5.4 真实成本（CA 门控）

| MCP Tool | RPC / HTTP | 说明 |
|----------|------------|------|
| `fusion_get_cost` | `fusion.cost.get` | `{ item, score, tier, ready, valid?, error? }` |
| `fusion_cost_status` | `fusion.cost.status` | 是否存在、`isReady`、API 版本 |

未装 CA：返回错误码（如 `CA_UNAVAILABLE`）。不做 craft tree、shopping list。

### 5.5 能力矩阵

| 工具组 | 纯客户端+JEI | 单人（JEI+CA） | 专用服务端（无 JEI，有 CA） |
|--------|--------------|----------------|------------------------------|
| status | ✓ | ✓ | ✓ |
| items（list；get+tags） | ✓ | ✓ | 错误码 |
| recipes（产出） | ✓ | ✓ | 错误码 |
| cost score+tier | ✗* | ✓ | ✓ |
| MCPFabric 控制面 | 若用户另装则走官方通道 | 同左 | 同左 |

\* 远程联机时成本需**服务端**安装本模组 + CA。

---

## 6. 风险

1. 自建 HTTP/MCP 相对「挂别人的 router」工程量更大，但换来独立安装与可扩展性。
2. AI 客户端 MCP 传输差异（HTTP vs 仅 stdio）：第一期以 HTTP MCP + 普通 HTTP 为主；stdio 适配按需后补。
3. JEI Runtime 时机、配方序列化、CA alpha：门控 + 版本表 + 明确错误码。
4. AGPL：compileOnly、不重打包第三方模组进 jar。
5. 大包 tag 过滤：`list` 支持 `tag=`，避免先拉全量再筛。
6. 嵌入式 HTTP 与游戏线程：查询在合适线程执行，避免卡住 tick。

---

## 7. 分期

| 阶段 | 内容 | 产出 |
|------|------|------|
| **P0** | FloatingBackpack 裁剪空工程 + AGPL + mods.toml | 可 `runClient` |
| **P1** | 自有 HTTP（客户端 `:25610` / 服 `:25611`）+ 可选 discovery + `fusion.capabilities`；MCP HTTP | 无 Node、无 MCPFabric 也能从游戏外打通 |
| **P2** | CA：score + tier | 成本查询（HTTP + MCP） |
| **P3** | JEI：分页物品（tags 仅 get）+ 产出配方 | 整合包物品/配方/分类 |
| **P4** | 错误码表、版本说明、HTTP/MCP 配置文档、与 MCPFabric 共存说明 | alpha |

顺序：P1 → P2 → P3。

---

## 8. P0 骨架清单

- 从 FloatingBackpack 拷贝并裁剪：Gradle Wrapper、MDG、`gradle.properties`、`.gitignore`
- `mod_id=mcfusionagent`、AGPL LICENSE、空 `@Mod`、`neoforge.mods.toml`（JEI / CA optional；MCPFabric 按需探测、非硬依赖）
- 目录占位：`bridge/` `rpc/` `compat/jei|complexity/`（`mcpfabric/` 探测可选）
- **不**建第一期必交的 `mcp-server/` Node 工程
- **不**复制背包玩法 / design / specs

---

## 9. 与 v0.3 的冲突对齐（以补充需求为准）

| 点 | v0.3 | 现结论（v0.4） |
|----|------|----------------|
| 伴生 Node MCP server | 第一期正式采用「双 MCP server」+ 仓库内 Node | **非必须**；Java 直连端口；Node 非第一期交付 |
| 对外接口 | 几乎只写 MCP，HTTP 仅为内部 bridge | **普通 HTTP 与 MCP 同为一等**对外接口 |
| MCPFabric | 「optional」+ 产品向「推荐双装」+ mods.toml 角色偏重 | **完全独立**；用户按需自装；可共存 |
| 能力缺失 | 多用 `unavailable` 表述 | 统一为 **错误码**（未装 JEI/CA 等） |
| 读写范围 | 偏「查询栈」 | 定位含外部读写；**第一期仍只做查询** |
| 历史路径 | 详述挂 router / Unified | 保留「已否决」摘要，主线不再围绕 MCPFabric |

---

## 10. 结论

v0.4 定案：**模组内 Java 监听（客户端 `:25610` / 专用服 `:25611`），普通 HTTP + MCP 同源**；不依赖、不 fork MCPFabric；**不要求**伴生 Node；发现文件可选默认关。差异化在可选 JEI/CA 查询；缺失依赖以错误码返回。第一期：status、物品分页（tags 仅 get）、产出配方、成本 score+tier。

第一期 alpha 文档已交付；后续为迭代增强（非本表 P0–P4 范围）。
