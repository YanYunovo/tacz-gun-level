# -*- coding: utf-8 -*-
"""UI 背景样品生成器（样品，不进游戏）。

产出到 tools/ui_assets/：
  _sample_panel_bg.png      共用面板贴图（256x256 画布，面板 176x168 画在左上角）
  _sample_all.png           四个界面的 3 倍渲染效果图（升级台/合成台/装配台/芯片自选）

设计方向：深色枪钢面板（TACZ 工业风）。注意：深色底上原版深灰文字（0x404040）
不可读，真要采纳时需要把各 Screen 的文字色翻成浅色（样品效果图里按翻色后的样子画）。
"""
from PIL import Image, ImageDraw, ImageFont
import os

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "ui_assets")
os.makedirs(OUT, exist_ok=True)

W, H = 176, 168  # 面板尺寸（与 VanillaPanel 一致）
CANVAS = 256
SCALE = 3

# ---- 色板：深色枪钢 + 黄铜点缀 ----
C_OUTER = (18, 20, 24)        # 最外圈近黑
C_EDGE_HI = (94, 102, 114)    # 上/左受光棱
C_EDGE_SH = (32, 35, 41)      # 下/背光棱
C_BODY = (66, 72, 82)         # 面板主体
C_BODY_HI = (72, 78, 89)      # 拉丝亮列
C_BODY_SH = (60, 66, 75)      # 拉丝暗列
C_ZONE = (48, 53, 61)         # 机器工作区（凹槽）
C_ZONE_TOP = (30, 33, 38)     # 凹槽上沿阴影
C_ZONE_BOT = (86, 93, 105)    # 凹槽下沿受光
C_TITLE = (56, 62, 71)        # 标题带
C_BRASS = (201, 162, 77)      # 黄铜亮
C_BRASS_DK = (122, 96, 43)    # 黄铜暗
C_RIVET = (24, 26, 30)
C_RIVET_HI = (130, 138, 150)
C_SLOT_BORDER = (14, 15, 18)  # 槽框
C_SLOT_BG = (36, 40, 46)
C_SLOT_TOP = (24, 26, 31)     # 槽内上阴影
C_SLOT_BOT = (78, 85, 97)     # 槽内下受光
C_ACCENT = (201, 162, 77)
C_BTN = (126, 130, 136)
C_BTN_HI = (172, 176, 182)
C_BTN_SH = (80, 84, 90)
C_BTN_BORDER = (22, 24, 28)

# 槽位坐标（照菜单真实数值；槽框画在格位 -1，与原版一致）
UPG_SLOTS = [44, 72, 122]
SLOT_Y = 38
SIX_X = [26, 48, 70, 104, 126, 148]
INV_Y, HOT_Y = 85, 143


def base_panel():
    img = Image.new("RGBA", (CANVAS, CANVAS), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, W - 1, H - 1), fill=C_OUTER)
    d.rectangle((2, 2, W - 3, H - 3), fill=C_BODY)
    for x in range(2, W - 2):  # 拉丝
        if x % 4 == 1:
            d.line((x, 3, x, H - 4), fill=C_BODY_HI)
        elif x % 4 == 3:
            d.line((x, 3, x, H - 4), fill=C_BODY_SH)
    d.line((2, 2, W - 3, 2), fill=C_EDGE_HI)
    d.line((2, 2, 2, H - 3), fill=C_EDGE_HI)
    d.line((2, H - 3, W - 3, H - 3), fill=C_EDGE_SH)
    d.line((W - 3, 2, W - 3, H - 3), fill=C_EDGE_SH)
    d.rectangle((3, 3, W - 4, 16), fill=C_TITLE)
    d.line((3, 15, W - 4, 15), fill=C_BRASS)
    d.line((3, 16, W - 4, 16), fill=C_BRASS_DK)
    # 机器工作区凹槽（y19~66，容纳三种机器的自定义区）
    d.rectangle((6, 19, W - 7, 66), fill=C_ZONE)
    d.line((6, 19, W - 7, 19), fill=C_ZONE_TOP)
    d.line((6, 19, 6, 66), fill=C_ZONE_TOP)
    d.line((6, 66, W - 7, 66), fill=C_ZONE_BOT)
    d.line((W - 7, 19, W - 7, 66), fill=C_ZONE_BOT)
    for rx, ry in [(4, 4), (W - 6, 4), (4, H - 6), (W - 6, H - 6)]:  # 角铆钉
        d.rectangle((rx, ry, rx + 1, ry + 1), fill=C_RIVET)
        d.point((rx, ry), fill=C_RIVET_HI)
    d.line((3, 70, W - 4, 70), fill=C_EDGE_SH)
    d.line((3, 71, W - 4, 71), fill=C_EDGE_HI)
    return img


def slot(d, x, y):
    """18x18 凹槽，画在物品格位 -1 的位置（与原版槽框对齐）"""
    d.rectangle((x, y, x + 17, y + 17), fill=C_SLOT_BG, outline=C_SLOT_BORDER)
    d.line((x + 1, y + 1, x + 16, y + 1), fill=C_SLOT_TOP)
    d.line((x + 1, y + 1, x + 1, y + 16), fill=C_SLOT_TOP)
    d.line((x + 1, y + 16, x + 16, y + 16), fill=C_SLOT_BOT)
    d.line((x + 16, y + 1, x + 16, y + 16), fill=C_SLOT_BOT)


def inv_slots(d):
    for row in range(3):
        for col in range(9):
            slot(d, 7 + col * 18, INV_Y - 1 + row * 18)
    for col in range(9):
        slot(d, 7 + col * 18, HOT_Y - 1)


def plus(d, cx, cy):
    d.line((cx - 2, cy, cx + 2, cy), fill=C_ACCENT)
    d.line((cx, cy - 2, cx, cy + 2), fill=C_ACCENT)


def arrow_right(d, cx, cy):
    """右向小箭头，cx 是尖尖所在的 x：杆 + 三列楔形（高度 5→3→1，尖朝右指向成品）"""
    d.line((cx - 6, cy, cx - 2, cy), fill=C_ACCENT)
    for i, w in enumerate((5, 3, 1)):
        d.line((cx - 2 + i, cy - w // 2, cx - 2 + i, cy + w // 2), fill=C_ACCENT)


def vanilla_button(d, x, y, w, h):
    """原版样式按钮的 1:1 示意（灰面 + 亮/暗棱 + 近黑边）"""
    d.rectangle((x, y, x + w - 1, y + h - 1), fill=C_BTN, outline=C_BTN_BORDER)
    d.line((x + 1, y + 1, x + w - 2, y + 1), fill=C_BTN_HI)
    d.line((x + 1, y + 1, x + 1, y + h - 2), fill=C_BTN_HI)
    d.line((x + 1, y + h - 2, x + w - 2, y + h - 2), fill=C_BTN_SH)
    d.line((x + w - 2, y + 1, x + w - 2, y + h - 2), fill=C_BTN_SH)


def screen_texture(base, screen):
    """在 1:1 贴图上摆该界面的槽位/箭头/按钮（游戏里就是这层）"""
    img = base.copy()
    d = ImageDraw.Draw(img)
    if screen == "upgrade":
        for sx in UPG_SLOTS:
            slot(d, sx - 1, SLOT_Y - 1)
        # 枪械 + 材料 → 成品：加号在枪械与材料之间的空隙，箭头尖指向成品
        plus(d, 65, SLOT_Y + 8)
        arrow_right(d, 114, SLOT_Y + 8)
    elif screen in ("synthesis", "chip"):
        for sx in SIX_X:
            slot(d, sx - 1, SLOT_Y - 1)
        # 六槽两组的间隙只有 4px，放不下标记（画上去会盖住中间那格真槽位），不画
    elif screen == "select":
        for row in range(2):
            for col in range(5):
                slot(d, 32 + col * 22 + 1, 20 + row * 22 + 1)
        vanilla_button(d, 144, 21, 24, 20)
        vanilla_button(d, 144, 43, 24, 20)
    inv_slots(d)
    return img


def load_font(size):
    for f in ("msyh.ttc", "msyhbd.ttc", "simhei.ttf"):
        p = os.path.join(os.environ.get("WINDIR", r"C:\Windows"), "Fonts", f)
        if os.path.exists(p):
            try:
                return ImageFont.truetype(p, size)
            except OSError:
                continue
    return ImageFont.load_default()


FONT_CACHE = {}


def text(d, x, y, s, size=9, fill=(228, 231, 236), anchor="la"):
    """文字画在放大后的图上；x/y/size 都是 GUI 像素（内部乘 SCALE）"""
    key = size * SCALE
    if key not in FONT_CACHE:
        FONT_CACHE[key] = load_font(key)
    d.text((x * SCALE, y * SCALE), s, font=FONT_CACHE[key], fill=fill, anchor=anchor)


def mockup(base, screen):
    img = screen_texture(base, screen).crop((0, 0, W, H))
    img = img.resize((W * SCALE, H * SCALE), Image.NEAREST).convert("RGB")
    d = ImageDraw.Draw(img)
    T_LIGHT = (228, 231, 236)
    T_DIM = (176, 181, 190)
    T_OK = (150, 220, 130)

    if screen == "upgrade":
        text(d, 8, 5, "枪械升级台")
        text(d, W // 2, 19, "当前等级 LV1 → LV2", anchor="ma")
        text(d, W // 2, 28, "需要：升级组件 I ×1", anchor="ma", fill=T_OK)
        for sx, label in zip(UPG_SLOTS, ("枪械", "材料", "成品")):
            text(d, sx + 9, 59, label, anchor="ma", fill=T_DIM)
    elif screen == "synthesis":
        text(d, 8, 5, "元素合成台")
        text(d, 57, 21, "合成核芯", anchor="ma", fill=T_DIM)
        text(d, 135, 21, "安装核芯", anchor="ma", fill=T_DIM)
        for sx, label in zip(SIX_X, ("素材", "载体", "成品", "枪械", "核芯", "成品")):
            text(d, sx + 9, 59, label, anchor="ma", fill=T_DIM)
    elif screen == "chip":
        text(d, 8, 5, "芯片装配台")
        text(d, 57, 21, "装配芯片", anchor="ma", fill=T_DIM)
        text(d, 135, 21, "拆下芯片", anchor="ma", fill=T_DIM)
        for sx, label in zip(SIX_X, ("枪械", "芯片", "成品", "枪械", "卸出", "成品")):
            text(d, sx + 9, 59, label, anchor="ma", fill=T_DIM)
    elif screen == "select":
        text(d, 8, 5, "选择一颗金芯片")
        text(d, 87, 64, "1/2页", anchor="ma", fill=T_DIM)
        for bx, by, label in ((144, 21, "上页"), (144, 43, "下页")):
            text(d, bx + 12, by + 6, label, size=8, anchor="ma", fill=(240, 240, 240))
    # 背包标题（所有界面一致；原版只有「物品栏」一行）
    text(d, 8, 72, "物品栏", fill=T_DIM)
    return img


def main():
    base = base_panel()
    base.save(os.path.join(OUT, "_sample_panel_bg.png"))

    previews = [mockup(base, s) for s in ("upgrade", "synthesis", "chip", "select")]
    pad = 14
    total_w = max(p.width for p in previews) + pad * 2
    total_h = sum(p.height for p in previews) + pad * (len(previews) + 1)
    sheet = Image.new("RGB", (total_w, total_h), (12, 12, 14))
    y = pad
    for p in previews:
        sheet.paste(p, (pad, y))
        y += p.height + pad
    sheet.save(os.path.join(OUT, "_sample_all.png"))
    print("saved:", OUT)


if __name__ == "__main__":
    main()
