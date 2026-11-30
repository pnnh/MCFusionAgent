# MCFusionAgent

Minecraft 1.21.1 / NeoForge 模组：在游戏内提供普通 HTTP 与 MCP 接口，对外暴露物品 / 配方 / 复杂度查询（JEI、Complexity Analyzer 为可选依赖）。

许可证：**AGPL-3.0-or-later**

## 开发

```bash
./gradlew test
./gradlew runClient
./gradlew runServer
```

桥接默认 `http://127.0.0.1:25610`；发现文件 `~/.mcfusionagent/bridge.json`。验收步骤见 [specs/001-http-bridge-capabilities/quickstart.md](specs/001-http-bridge-capabilities/quickstart.md)。

规划见 [docs/plan/mcp-fusion-agent.md](docs/plan/mcp-fusion-agent.md)。
