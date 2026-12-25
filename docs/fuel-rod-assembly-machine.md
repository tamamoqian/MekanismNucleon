# 燃料棒组装机

单方块机器，方块 ID：`meknuc:fuel_rod_assembly_machine_block`。

- 使用 Mekanism 灌注机模型与贴图。
- 第一个物品输入槽严格只接受 `meknuc:empty_fuel_unit` 空燃料棒。
- 第二个物品输入槽接受 JSON 配方中的燃料材料。
- 一个输出槽输出带 `rod_type` 数据组件的 `meknuc:fuel_rod`。
- 配方类型为 `meknuc:fuel_rod_assembly`，使用 `empty_fuel`、`material` 和 `output` 三个字段。

示例：

```json
{
  "type": "meknuc:fuel_rod_assembly",
  "empty_fuel": {"count": 1, "item": "meknuc:empty_fuel_unit"},
  "material": {"count": 1, "item": "meknuc:uranium_235_particle_fuel"},
  "output": {
    "id": "meknuc:fuel_rod",
    "count": 1,
    "components": {"meknuc:rod_type": "uranium_235_mox_fuel_rod"}
  }
}
```
