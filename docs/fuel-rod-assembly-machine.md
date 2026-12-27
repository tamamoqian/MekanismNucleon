# 燃料棒组装机

单方块机器，方块 ID：`meknuc:fuel_rod_assembly_machine_block`。

- 使用 Mekanism 灌注机模型与贴图。
- 第一个物品输入槽严格只接受 `meknuc:empty_fuel_unit` 空燃料棒。
- 其余三个物品输入槽对应配方里的 `materials` 列表，最多三项；每项可带可选 `count`（缺省 1），合计数量从材料槽取用。
- 一个输出槽输出配方指定的独立燃料棒物品；当前配方均为 `unsintered_*` 未烧结棒。
- 未烧结棒不能直接装堆，需要用原版熔炼（`minecraft:smelting`）烧结成对应的新鲜燃料棒。
- 配方类型为 `meknuc:fuel_rod_assembly`，使用 `empty_fuel`、`materials` 和 `output` 三个字段；`empty_fuel`、`materials` 每项与 `output` 都支持可选 `count`。

示例：

```json
{
  "type": "meknuc:fuel_rod_assembly",
  "empty_fuel": {"item": "meknuc:empty_fuel_unit"},
  "materials": [
    {"item": "meknuc:uranium_235_oxide_fuel_pellet"},
    {"item": "meknuc:uranium_235_oxide_fuel_pellet"},
    {"item": "meknuc:uranium_235_oxide_fuel_pellet"}
  ],
  "output": {
    "id": "meknuc:unsintered_uranium_235_mox_fuel_rod"
  }
}
```
