# 高速气体离心机

单方块机器，方块 ID：`meknuc:high_speed_gas_centrifuge`。

## 功能

- 使用 Mekanism 离心机模型与贴图（`mekanism:block/isotopic_centrifuge` 的模型资源）。
- 1 个气体输入罐（容量 100,000 mB），3 个气体输出罐（每个容量 10,000 mB）。
- 输入与输出气体罐都提供 Mekanism 化学品能力，可用管道自动输入/输出。
- 提供输入气体容器槽、三个输出气体容器槽和能量槽，可在 GUI 中直接放入对应容器。
- 使用 Mekanism 标准机器界面元素（化学品仪表、能量条、能量页签、进度条、升级页签）。
- 支持 Mekanism 速度升级和能量升级；基础处理时间 100 tick，基础能耗 2,000 FE/t，内部能量缓存 500,000 FE（容量由 `TileEntityHighSpeedGasCentrifuge` 中的常量决定）。
- 使用 Mekanism 标准 Java GUI（`MeknucHighSpeedGasCentrifugeGui`，面板 `200×194`）：输入仪表 `(14,17)`、三个输出仪表 `(112,16)` / `(134,16)` / `(156,16)`（仪表框 18×60）、`LARGE_RIGHT` 进度条 `(46,46)`、右侧竖向能量条 `(180,18)`、状态屏 `(46,24)`（48×20，文字水平居中）；槽位为输入 `(15,82)`、输出 `(113,82)` / `(135,82)` / `(157,82)`、能量物品槽 `(62,82)`。槽位坐标是物品位置、底图 18×18 向外扩 1 px，因此按上游 `ChemicalCrystallizer` 的写法取 `仪表 x + 1`，使槽位边框与仪表边框重合；仪表与槽位整体下移 6 px，避免顶到标题。

## JSON 配方

配方类型：`meknuc:high_speed_gas_centrifuge`

位置：`data/meknuc/recipe/high_speed_gas_centrifuge/*.json`

```json
{
  "type": "meknuc:high_speed_gas_centrifuge",
  "input": {
    "chemical": "meknuc:uranium_plutonium_nitrate_fission_residue_mixture",
    "amount": 1000
  },
  "outputs": [
    {
      "id": "meknuc:uranium_238",
      "amount": 500
    },
    {
      "id": "meknuc:plutonium_239",
      "amount": 200
    },
    {
      "id": "meknuc:technetium_99",
      "amount": 50
    }
  ]
}
```

字段说明：

- `input`：使用 Mekanism 的 `ChemicalStackIngredient` JSON 格式；单化学品写法为 `chemical` + `amount`，也支持 Mekanism 的化学品标签写法。
- `outputs`：输出化学品列表，数量必须为 1~3；每个条目使用 Mekanism `ChemicalStack` 格式（`id` + `amount`），同一配方不能重复列出相同输出化学品。
- 处理时间和单次处理耗能由机器固定属性决定，而不是写在每个配方中；速度/能量升级会按 Mekanism 公式改变处理时间和每 tick 能耗。

## 运行规则

1. 从输入罐读取当前气体，按配方加载顺序查找第一条可匹配的配方。
2. 检查输出罐是否能容纳该配方的全部输出；任一输出罐被其他气体占用或空间不足时暂停，不会丢失当前进度。
3. 能量不足时暂停；输入被移走或不再满足配方时重置进度。
4. 进度达到要求后一次性扣除输入气体并把全部输出写入对应输出罐；输出罐按配方列表顺序依次对应三个输出槽。
