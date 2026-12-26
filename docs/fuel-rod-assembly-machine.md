# 燃料棒组装机

单方块机器，方块 ID：`meknuc:fuel_rod_assembly_machine_block`。

- 使用 Mekanism 灌注机模型与贴图。
- 第一个物品输入槽严格只接受 `meknuc:empty_fuel_unit` 空燃料棒。
- 其余三个物品输入槽接受 JSON 配方中的燃料材料，按配方声明的数量从这些槽位取用。
- 一个输出槽输出配方指定的独立燃料棒物品；当前配方均为 `unsintered_*` 未烧结棒。
- 未烧结棒不能直接装堆，需要用原版熔炼（`minecraft:smelting`）烧结成对应的新鲜燃料棒。
- 配方类型为 `meknuc:fuel_rod_assembly`，使用 `empty_fuel`、`material` 和 `output` 三个字段。

示例：

```json
{
  "type": "meknuc:fuel_rod_assembly",
  "empty_fuel": {"count": 1, "item": "meknuc:empty_fuel_unit"},
  "material": {"count": 3, "item": "meknuc:uranium_235_oxide_fuel_pellet"},
  "output": {
    "id": "meknuc:unsintered_uranium_235_mox_fuel_rod",
    "count": 1
  }
}
```
