# 球磨机

单方块机器，方块 ID：`meknuc:ball_mill`。

## 功能

- 使用 Mekanism 粉碎机的模型与贴图（`mekanism:block/crusher` 与 `mekanism:block/crusher_active`）。
- **与 GUI 一一对应**：1 个物品输入槽（`input:0`）、2 个物品输出槽（`output:0`、`output:1`），另有能量容器与原生物品/能量侧面配置。
- 每份配方只接受 **1 个物品输入**并产出 **1~2 个物品输出**；输出列表第 1 项进入 `output:0`，第 2 项（如有）进入 `output:1`。
- 使用 Mekanism 标准 GUI 运行时布局：`assets/meknuc/mekgui/layout/ball_mill.json`，默认能量缓存 1,000,000 FE。
- 支持 Mekanism 速度升级和能量升级；基础处理时间 200 tick，基础能耗 1,000 FE/t。
- JEI 配方显示与实际 GUI 使用同样的槽位布局：左侧 1 个输入槽 `(39,38)`，中间 `LARGE_RIGHT` 进度条 `(64,42)`，右侧 2 个输出槽 `(120,39)` / `(144,39)`。

## JSON 配方

配方类型：`meknuc:ball_mill`

位置：`data/meknuc/recipe/ball_mill/*.json`

```json
{
  "type": "meknuc:ball_mill",
  "input": {
    "count": 1,
    "item": "meknuc:high_strength_alloy_ingot"
  },
  "outputs": [
    {
      "id": "meknuc:high_strength_alloy_dust",
      "count": 1
    }
  ]
}
```

双输出示例：

```json
{
  "type": "meknuc:ball_mill",
  "input": {
    "count": 1,
    "item": "meknuc:zircaloy_ingot"
  },
  "outputs": [
    {
      "id": "meknuc:zirconium_dust",
      "count": 2
    },
    {
      "id": "meknuc:beryllium_dust",
      "count": 1
    }
  ]
}
```

字段说明：

- `input`：唯一的物品输入，使用 Mekanism `ItemStackIngredient` 格式（`count` + `item`/`tag`，可使用 `count` 指定每份操作消耗数量）。
- `outputs`：1~2 个物品输出，按顺序对应 `output:0`、`output:1`；每项使用 `ItemStack` 格式（`id`、`count`，可包含 `components`），数量必须为 1~64。
- 不再使用旧的 `inputs` 数组、`output` 单对象、`input_slots`、`output_slot` 字段；旧多输入配方无法在单输入 GUI 中运行，已归档到 `docs/legacy-ball-mill-recipes/`。
- `duration` 可省略，默认 200 tick；`energy` 可省略，默认 1,000 FE/t。速度/能量升级仍按 Mekanism 公式改变处理时间与每 tick 能耗。

## 运行规则

1. 每 tick 在唯一输入槽 `input:0` 中查找第一条可满足的配方。
2. 若输入物品被移走或数量不足，重置进度；能量不足、任一输出放不下产物时暂停并保留进度。
3. 进度完成后消耗输入物品，并依次把产物写入 `output:0`、`output:1`；单批每个产物不超过一组，超出可用空间时不会开工。
4. `output:0`、`output:1` 都是真实容器槽位，可被物品管道抽出，也可被 Mekanism 原生自动弹出；能量物品充电槽仍保留在方块实体中但不在此布局显示，外部供能走能量容器/线缆。

## 槽位对齐约定

以后新增或改版机器时，配方类型中的输入/输出项必须与 `mekgui/layout/<机器id>.json` 中实际显示的输入/输出槽数量、顺序一一对应；不要再让配方声明 GUI 上不存在的槽位。MekGuiEditor 的“修改逻辑”会按此规则校验球磨机配方：恰好 1 个物品输入行、1~2 个物品输出行。
