# ViScriptShop 导出示例

用 MCFusionAgent（JEI 元数据 + Complexity Analyzer score）生成 ViScriptShop `.shop` 商店文件的参考流水线。

## 货币阶梯（低 → 高）

1. VSS 虚拟金币（`money`）
2. LC 铜币 → 铁币 → 金币 → 绿宝石币 → 钻石币 → 下界合金币（默认 ×10）
3. 原版 `minecraft:emerald` 与 LC 绿宝石币 **同值**（ATM 可兑）；商店另有兑换条目

定价：score → VSS → **最多 2 档高面值优先**，余数抹零；卖价默认抽成 20%。

## 准备

```bash
# 1) 游戏：客户端进世界，JEI/CA ready；在 mcfusionagent-client.toml 设 bridge.authToken
export MCFUSION_TOKEN='你的令牌'

# 2) Python venv（仓库内）
cd examples/vssshop
# 若 shell 把 uv 写成 alias，请用绝对路径：
/Users/$USER/.local/bin/uv venv .venv
/Users/$USER/.local/bin/uv pip install --python .venv/bin/python -r requirements.txt
```

Cursor MCP：项目已含 [`.cursor/mcp.json`](../../.cursor/mcp.json)，需导出 `MCFUSION_TOKEN` 后重启 Cursor。游戏桥接默认 `http://127.0.0.1:25610/mcp`。

## 试运行 vs 全量

| 命令 | 效果 |
|------|------|
| `--query ore --limit 15` | 只搜含 ore 的物品，最多收下 15 条 → 分类往往只有「材料」+「货币兑换」 |
| **不加参数** | **不是全量**：默认 `--limit 20`、`--namespace minecraft` |
| `--limit 0` | 在当前 query/namespace 过滤下**不截断条数**（仍受 namespace/query 限制） |
| `--limit 0 --all-namespaces` | JEI 全模组列表（仍会跳过 CA 无效/排除表），耗时最长 |

`--query ore` 时左侧几乎只有「材料」是正常的：矿石都归到该分类，「货币兑换」是脚本固定追加的。

全量示例：

```bash
.venv/bin/python scripts/export_shop.py \
  --token "$MCFUSION_TOKEN" \
  --limit 0 \
  --all-namespaces \
  --format all
```

控制台与 `out/logs/export_shop-<时间戳>.log`（以及 `out/logs/latest.log`）会打印进度与错误。

**游戏未开 / 已关闭**时桥接 `127.0.0.1:25610` 会 Connection refused；脚本会捕获并以中文提示退出（码 2），不再抛出长栈。需先 `runClient` 进世界再导出。

### 小样本试运行

```bash
.venv/bin/python scripts/export_shop.py \
  --token "$MCFUSION_TOKEN" \
  --namespace minecraft \
  --query ore \
  --limit 15 \
  --format all
```

输出在 `out/items.json`、`out/items.csv`、`out/mcfusion_export.shop`。

仅预览不写盘：

```bash
.venv/bin/python scripts/export_shop.py --token "$MCFUSION_TOKEN" --limit 5 --dry-run
```

## 过滤配置（ATM10 等大型包）

`config/default_pricing.toml` 的 `[filters]` 已按大型 NeoForge 包（ATM10 8.x 风格）补强：

- **前缀/后缀够用吗？** 对原版技术方块、`_spawn_egg` 够用；对整包 **不够**——各模组 creative/infinite 命名不统一。
- 现支持：`exclude_mod_ids`、`exclude_id_contains`、`exclude_exact_ids`（外加原有 prefix/suffix），并默认 `require_ca_valid = true`。
- 全量时仍建议按命名空间拆多个 `.shop`；单模组物品也很多时加 `--buy-only`、`--max-per-category 80`。ATM 级「整包当一个店」体验会很差（搜索/滚动），导出只适合当原料。
- **Upload 报错** `Trade Item A and Trade Item B cannot both be empty`：旧导出把目录做成了「以物换物」却只填 VSS `money`。现目录分类为 `shopType.currency`（纯货币，A/B 可空），「货币兑换」仍为以物换物。请重新导出后再 Upload。

细节与体积估算见 [DESIGN.md](./DESIGN.md)。

## 定价 / 过滤单测（无需游戏）

```bash
.venv/bin/python scripts/test_pricing.py
.venv/bin/python scripts/test_filters.py
.venv/bin/python scripts/test_shop_nbt.py
```

## 游戏内验收

1. `./gradlew runClient`（默认带 JEI/CA；可选 ViScriptShop：不加 `-PnoVss`）
2. 将 `out/mcfusion_export.shop` 拷到存档/服务器的 `ldlib2/assets/viscript_shop/shop/`（按 VSS 文档）
3. `/viscript_shop reload` 后 `/viscript_shop open mcfusion_export`

关闭 VSS 开发依赖：`./gradlew runClient -PnoVss`。

## 文档

- [DESIGN.md](./DESIGN.md) — schema / 公式
- [TASKS.md](./TASKS.md) — 任务勾选
