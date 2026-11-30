# Research: CA 成本查询

## 依赖坐标

- **Decision**: `compileOnly` + `localRuntime` 使用 `maven.modrinth:complexity-analyzer:0.9.6-alpha-1.21.1`（NeoForge 1.21.1 当前最新 alpha）。`mods.toml` 已有 optional `complexityanalyzer` + `AFTER`。
- **Rationale**: 与官方 API.md / Modrinth 文档一致；slug 可用版本号解析。
- **Alternatives considered**: 版本 id `cQQnqbqd`——不如版本号可读；钉旧 0.7——丢失新 tier。

## API 用法

- **Decision**: `ComplexityAnalyzerAPI.isAvailable()` / `getOptional()`；`isReady()`；`items().getComplexity(Item)`；`items().getCategory(Item)`；可选 `isAnalyzed` / `getDetailed` 辅助 valid。
- **Rationale**: 官方公开 API；计划文档已指向此路径。
- **Alternatives considered**: 解析 CA 导出 JSON——脆弱；反射无 compileOnly——失去类型检查。

## 哨兵值与 JSON

- **Decision**: `score == -1` 或 `!Double.isFinite(score)`（含 Infinity/NaN）→ `valid=false`，附 `error`（`UNCALCULABLE` / `UNOBTAINABLE`）。JSON 中 Infinity 用字符串 `"Infinity"` 或分字段 `scoreInfinite: true` + 省略数值；选定：**`score` 用 Number 或 null，另加 `scoreSpecial`: `null` | `"infinity"` | `"nan"`**，有限数只填 `score`。
- **Rationale**: 标准 JSON 无 Infinity；契约需机器可读。
- **Alternatives considered**: 一律字符串——破坏数值比较；静默 clamp——丢失语义。

## 物品解析

- **Decision**: 参数 `item` 为 registry id（`namespace:path`）；`BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id))`；缺失 → `ITEM_NOT_FOUND`。
- **Rationale**: 简单稳定；本 feature 不做 NBT/JEI 变体。
- **Alternatives considered**: 显示名模糊匹配——非本阶段。

## 侧与就绪

- **Decision**: 无逻辑服务器或 API 未 install → `CA_UNAVAILABLE`；install 但 `!isReady()` → `CA_NOT_READY`。
- **Rationale**: 规格 FR-003/004；CA 文档：服务端启动后 install，分析完成前 ready=false。

## capabilities

- **Decision**: `tools.cost.available = ModPresence.complexityAnalyzer() && ComplexityAccess.isReady()`；否则 error `CA_UNAVAILABLE` 或 `CA_NOT_READY`。
- **Rationale**: FR-007。
