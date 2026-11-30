# 版本说明（Alpha）

| 项 | 值 |
|----|-----|
| 模组 | MCFusionAgent `mcfusionagent` |
| 版本 | **0.1.0**（alpha） |
| Minecraft | **1.21.1** |
| NeoForge | **21.1.251+** |
| 许可证 | AGPL-3.0-or-later |

## 已交付（第一期查询面）

| 阶段 | 内容 | Spec |
|------|------|------|
| P1 | 进程内 HTTP + MCP、health、capabilities、分端端口与配置、可选发现文件 | `001-http-bridge-capabilities` |
| P2 | Complexity Analyzer：score + tier | `002-ca-cost-query` |
| P3 | JEI：物品分页/详情、产出配方 list/get | `003-jei-items-recipes` |
| P4 | 错误码表、配置指南、共存与版本文档 | `004-docs-alpha` |

## 明确非目标（本 alpha）

- 伴生 Node / stdio-only MCP 适配层  
- 依赖或 fork MCPFabric  
- 非 loopback 远程绑定  
- 写入类游戏操作（改背包、下命令等）  
- JEI 原料反查、流体、GUI 坐标级配方布局  
- CA 成本树 / 全量列表（仅 score + tier）

## 稳定性预期

Alpha：协议与错误码以当前文档为准，后续小版本可能增补字段；破坏性变更会抬升版本并改文档。反馈请附 `latest.log` 与 `fusion.capabilities` 输出。
