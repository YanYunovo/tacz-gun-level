# 永恒枪械工坊风格机器资源（Minecraft Java 1.20.1 / Fabric）

包含：
- 芯片装配台：`chip_assembly_table`
- 枪械升级台：`gun_upgrade_table`
- 每台机器的 Minecraft 方块模型 JSON、方块状态 JSON、物品模型 JSON
- 独立 PNG 像素贴图（深色金属、金色、青蓝发光、屏幕等）
- OBJ + MTL 可编辑三维源文件

## 使用方式
1. `minecraft_1.20.1_fabric` 文件夹是资源包骨架，可重命名 `assets/eternal_gunsmith` 中的命名空间以匹配你的模组 ID。
2. 将该文件夹内容作为资源包内容合并进资源包，或把 `assets/eternal_gunsmith` 合并进模组的 `src/main/resources/assets/eternal_gunsmith/`。
3. 方块 JSON 已引用 `eternal_gunsmith:block/...` 贴图路径。
4. `source_obj` 中的 OBJ/MTL 可用 Blender、Blockbench（通过 OBJ 导入）或其他 3D 工具继续编辑。

## 重要说明
- 这是模型与贴图资源，不是完整 Fabric 模组工程；它不会自行注册方块，也不包含 Java 注册代码。
- 模型为 Minecraft 原生 JSON cuboid elements，尺寸按 0–16 方块坐标设计；当前为静态装饰模型。
- 发光贴图使用亮色像素模拟视觉发光；真正的动态发光效果需要光照/渲染器支持。
- 建议先在测试世界中检查模型朝向、碰撞箱与贴图效果，并按模组的实际注册代码配置对应方块。
