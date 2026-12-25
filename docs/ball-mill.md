# 球磨机

单方块机器，方块 ID：`meknuc:ball_mill`。

## 功能

- 使用 Mekanism 粉碎机的模型与贴图（`mekanism:block/crusher` 与 `mekanism:block/crusher_active`）。
- 4 个物品输入槽，1 个物品输出槽，另有 1 个能量容器槽。
- 输入槽按任意顺序共同匹配配方；同一配方需要的物品可以从多个输入槽合计。
- 输出槽只接受配方产物，支持物品管道自动输入/输出。
- 使用 Mekanism 标准机器界面元素（能量条、能量页签、进度条、升级与红石页签）。
- 支持 Mekanism 速度升级和能量升级；基础处理时间 200 tick，基础能耗 1,000 FE/t，内部能量缓存 1,000,000 FE。

## JSON 配方

配方类型：`meknuc:ball_mill`

位置：`data/meknuc/recipe/ball_mill/*.json`

```json
{
  "type": "meknuc:ball_mill",
  "inputs": [
    {
      "count": 1,
      "item": "meknuc:beryllium_dust"
    },
    {
      "count": 1,
      "item": "meknuc:boron_dust"
    }
  ],
  "output": {
    "id": "meknuc:high_strength_alloy_dust",
    "count": 1
  }
}
```

字段说明：

- `inputs`：1~4 个物品输入，每个使用 Mekanism 的 `ItemStackIngredient` 格式（`count` + `item` 或 `tag`）。
- `output`：唯一物品输出，使用 `ItemStack` 格式（`id`、`count`，可包含组件）；数量必须为 1~64。
- 不能超过 4 个输入条目；输入槽中的物品顺序不影响匹配。
- 处理时间与单次处理耗能由机器固定属性决定；速度/能量升级按 Mekanism 公式改变处理时间与每 tick 能耗。

## 运行规则

1. 每 tick 从物品输入槽中查找第一条可满足的配方。
2. 若输入物品被移走或不再满足当前配方，重置进度；输出槽已满或能量不足时暂停并保留进度。
3. 进度完成后按匹配计划消耗四个输入槽中的物品，并把产物写入输出槽。
