# -*- coding: utf-8 -*-
"""把选定的深色枪钢面板做成真正的 GUI 贴图（256x256 画布，面板 176x168 画在左上角）。

产出（写入两个仓库的 assets/tacz_gun_level/textures/gui/）：
  machine_upgrade.png  升级台：工作区烘焙 3 个凹槽 + 黄铜 +/→ 标记
  machine_six.png      元素合成台/芯片装配台共用：6 个凹槽 + 两组标记
  chip_select.png      芯片自选：工作区留空（网格按实际芯片数动态补框），
                       备用槽格画在 (200,8) 供 VanillaPanel.slotFrame 取用

槽位坐标照各菜单的真实数值；复用 make_ui_sample.py 的色板与绘制函数，
改配色去改那份的常量，两边一起变。
"""
import os

from PIL import Image, ImageDraw

from make_ui_sample import (base_panel, slot, inv_slots, plus, arrow_right,
                            SLOT_Y, INV_Y, HOT_Y, W, H)

HERE = os.path.dirname(os.path.abspath(__file__))
TARGETS = [
    os.path.normpath(os.path.join(HERE, "..", "src", "main", "resources",
                                  "assets", "tacz_gun_level", "textures", "gui")),
    os.path.normpath(os.path.join(HERE, "..", "..", "tacz-gun-level-forge",
                                  "src", "main", "resources",
                                  "assets", "tacz_gun_level", "textures", "gui")),
]


def bake(name):
    img = base_panel()
    d = ImageDraw.Draw(img)
    if name == "machine_upgrade":
        for sx in (44, 72, 122):
            slot(d, sx - 1, SLOT_Y - 1)
        # 枪械 + 材料 → 成品：加号在枪械(43~60)与材料(71~88)之间的空隙正中，
        # 箭头杆+楔形画在材料与成品之间（89~120），尖尖(114)指向成品那格
        plus(d, 65, SLOT_Y + 8)
        arrow_right(d, 114, SLOT_Y + 8)
    elif name == "machine_six":
        # 六槽两组的槽间距只有 4px，放不下标记（画上去会盖住中间那格真槽位），
        # 所以这台只有凹槽；+→ 标记只在升级台（素材与成品之间有 30px 空隙）有
        for sx in (26, 48, 70, 104, 126, 148):
            slot(d, sx - 1, SLOT_Y - 1)
    elif name == "chip_select":
        # 备用槽格：运行时 slotFrame 从 (200,8) 取这格 18x18 动态补框
        slot(d, 200, 8)
    inv_slots(d)
    return img


def main():
    texs = {name: bake(name) for name in ("machine_upgrade", "machine_six", "chip_select")}
    for target in TARGETS:
        os.makedirs(target, exist_ok=True)
        for name, tex in texs.items():
            tex.save(os.path.join(target, "%s.png" % name))
        print("wrote", target)
    # 自检预览：3 倍最近邻铺在中灰底上
    pad = 8
    sheet = Image.new("RGB", ((W * 3 + pad * 2) * 3 + pad * 4, H * 3 + pad * 2), (96, 96, 96))
    x = pad
    for tex in texs.values():
        big = tex.crop((0, 0, W, H)).resize((W * 3, H * 3), Image.NEAREST).convert("RGB")
        sheet.paste(big, (x, pad))
        x += W * 3 + pad
    sheet.save(os.path.join(HERE, "ui_assets", "_gui_textures_preview.png"))
    print("preview ui_assets/_gui_textures_preview.png")


if __name__ == "__main__":
    main()
