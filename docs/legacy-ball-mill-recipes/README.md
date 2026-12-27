# 球磨机旧多输入配方归档

这里的配方来自单输入双输出 GUI 对齐改造之前。旧配方依赖 4 输入/1 输出或 2 输入/1 输出，无法在
`assets/meknuc/mekgui/layout/ball_mill.json` 实际显示的 1 个输入槽 + 2 个输出槽中手动操作，
因此不再放在 `data/meknuc/recipe/ball_mill/` 中加载。

- `high_strength_alloy_dust.json.txt`：旧配方为铍粉 + 硼粉 + 铬粉 + 钍粉 → 高强合金粉。现改为高强合金锭 → 高强合金粉（球磨回收）。
- `zircaloy_ingot.json.txt`：旧配方为 2 锆粉 + 1 铍粉 → 锆合金锭。现改为锆合金锭 → 2 锆粉 + 1 铍粉（球磨回收，使用两个真实输出槽）。

新规则：`meknuc:ball_mill` 的 JSON 为 `input`（单个物品输入）和 `outputs`（1~2 个物品输出）。
