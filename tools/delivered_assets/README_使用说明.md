# 永恒枪械工坊机器模型·高精度优化版

目标环境：Minecraft Java 1.20.1 / Fabric。

## 本包内容
- `source_obj/`：细化后的 OBJ 模型和 MTL 材质定义，可用 Blender/Blockbench（导入 OBJ）继续编辑。
- `textures/`：独立 64×64 像素风材质。
- `minecraft_1.20.1_fabric/`：方块模型 JSON、物品模型、方块状态与资源包元数据。
- 两台设备分别为芯片装配台和枪械升级台，包含多层底座、金属护角、抽屉/散热槽、灯带、控制屏、支架与各自专属工作组件。

## 导入
将 `minecraft_1.20.1_fabric/assets/eternal_gunsmith` 合并到模组工程 `src/main/resources/assets/eternal_gunsmith`。若你的命名空间不同，请同步修改 JSON 中的 `eternal_gunsmith`。方块注册代码不包含在本资源包内。

## 注意
这些是细化后的原创方块化资源，不是官方游戏素材。JSON 已生成并做语法检查；尚未在实际 Minecraft 客户端中验证加载、光照和碰撞。OBJ 使用盒体细节构建，便于后续在 Blockbench/Blender 中继续细修。
