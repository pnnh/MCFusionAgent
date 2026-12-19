# MCFusionAgent

Minecraft 1.21.1 / NeoForge 模组：在游戏内提供普通 HTTP 与 MCP 接口，对外暴露原生物品 / 产出配方查询；JEI 为可选客户端增强，Complexity Analyzer 为可选成本依赖。

许可证：**AGPL-3.0-or-later**

## 开发

```bash
./gradlew test
./gradlew runClient
./gradlew runServer
```

桥接默认客户端 `http://127.0.0.1:25610`、专用服务端 `25611`。验收步骤见 [specs/006-native-item-queries/quickstart.md](specs/006-native-item-queries/quickstart.md) 与 [specs/007-native-recipe-queries/quickstart.md](specs/007-native-recipe-queries/quickstart.md)。

规划见 [docs/plan/mcp-fusion-agent.md](docs/plan/mcp-fusion-agent.md)。
