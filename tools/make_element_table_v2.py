# -*- coding: utf-8 -*-
"""元素合成台 v2：西方幻想 × 现代军械融合建模（源件生成器）。

结构自下而上：军械弹药箱基座（铆钉/通风槽/警示条/正面前弹匣槽）→ 枪钢操作台面
（黄铜包边 + 正面控制面板）→ 符文石祭坛（四级台阶 + 四角小柱）→ 黄铜符文笼
（双环 + 四立柱）抱着中央浮空元素水晶。

只写源件（machine_assets 的贴图与模型 JSON），装进游戏跑 make_machine_models.py，
预览跑 preview_machine_models.py。全部轴对齐（预览渲染器不支持元素旋转）。
"""
import io
import json
import os
import random

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
TEX_DIR = os.path.join(HERE, "machine_assets", "textures", "element_synthesis")
MODEL_PATH = os.path.join(HERE, "machine_assets", "models", "element_synthesis_table.json")

rng = random.Random(20261024)


def noise_fill(d, x0, y0, x1, y1, base, amp, horizontal=True):
    """带拉丝噪点的填充：horizontal=True 时横向条纹（枪钢拉丝），否则竖向。"""
    for y in range(y0, y1):
        for x in range(x0, x1):
            n = rng.uniform(-amp, amp)
            if horizontal:
                n = n * 0.4 + (rng.uniform(-amp, amp) if x % 4 == 0 else 0)
            c = tuple(max(0, min(255, round(v + n))) for v in base)
            d.point((x, y), fill=c)


def tex_gunmetal():
    im = Image.new("RGB", (16, 16))
    d = ImageDraw.Draw(im)
    noise_fill(d, 0, 0, 16, 16, (62, 68, 76), 7)
    d.line((0, 0, 15, 0), fill=(96, 103, 112))     # 顶受光
    d.line((0, 15, 15, 15), fill=(40, 44, 50))     # 底背光
    return im


def tex_gunmetal_dark():
    im = Image.new("RGB", (16, 16))
    d = ImageDraw.Draw(im)
    noise_fill(d, 0, 0, 16, 16, (44, 48, 55), 6)
    d.line((0, 0, 15, 0), fill=(66, 72, 80))
    d.line((0, 15, 15, 15), fill=(30, 33, 38))
    return im


def tex_gunmetal_rivet():
    im = tex_gunmetal().copy()
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 15), outline=(36, 40, 46))
    for cx, cy in ((2, 2), (13, 2), (2, 13), (13, 13)):
        d.point((cx, cy), fill=(110, 118, 128))
        d.point((cx, cy + 1), fill=(30, 33, 38))
    return im


def tex_vent():
    im = tex_gunmetal_dark().copy()
    d = ImageDraw.Draw(im)
    for y in (3, 6, 9, 12):
        d.line((2, y, 13, y), fill=(16, 18, 22))
        d.line((2, y + 1, 13, y + 1), fill=(70, 76, 84))
    return im


def tex_stripe():
    im = Image.new("RGB", (16, 16))
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 15), fill=(24, 24, 26))
    for k in range(-16, 32, 8):
        d.line((k, 15, k + 16, 0), fill=(196, 148, 40), width=3)
    return im


def tex_brass():
    im = Image.new("RGB", (16, 16))
    d = ImageDraw.Draw(im)
    noise_fill(d, 0, 0, 16, 16, (185, 138, 66), 9)
    d.line((0, 0, 15, 0), fill=(226, 186, 116))
    d.line((0, 15, 15, 15), fill=(130, 92, 38))
    return im


def tex_brass_dark():
    im = Image.new("RGB", (16, 16))
    d = ImageDraw.Draw(im)
    noise_fill(d, 0, 0, 16, 16, (140, 100, 44), 8)
    d.line((0, 0, 15, 0), fill=(178, 134, 68))
    d.line((0, 15, 15, 15), fill=(96, 66, 26))
    return im


def tex_stone_rune():
    im = Image.new("RGB", (16, 16))
    d = ImageDraw.Draw(im)
    noise_fill(d, 0, 0, 16, 16, (78, 82, 98), 6, horizontal=False)
    # 凿刻的幻想符文：亮色棱角笔画 + 一笔发光的青色
    glyph = [(3, 3, 3, 6), (3, 6, 6, 6), (6, 4, 6, 7), (9, 3, 12, 3), (10, 3, 10, 7),
             (9, 7, 12, 7), (3, 10, 7, 10), (5, 10, 5, 13), (9, 10, 9, 13), (9, 13, 12, 13)]
    for x0, y0, x1, y1 in glyph[:-2]:
        d.line((x0, y0, x1, y1), fill=(122, 128, 150))
    for x0, y0, x1, y1 in glyph[-2:]:
        d.line((x0, y0, x1, y1), fill=(120, 226, 244))   # 发光那笔
    return im


def tex_crystal():
    im = Image.new("RGB", (16, 16), (72, 190, 224))
    d = ImageDraw.Draw(im)
    for r in range(8, 0, -1):                          # 径向亮心
        t = r / 8.0
        c = (int(72 + (232 - 72) * (1 - t)), int(190 + (253 - 190) * (1 - t)),
             int(224 + (255 - 224) * (1 - t)))
        d.ellipse((8 - r, 8 - r, 7 + r, 7 + r), fill=c)
    for x0, y0, x1, y1 in ((8, 0, 8, 15), (0, 8, 15, 8), (2, 2, 13, 13), (13, 2, 2, 13)):
        d.line((x0, y0, x1, y1), fill=(150, 240, 252))  # 棱线
    return im


def tex_panel():
    im = tex_gunmetal().copy()
    d = ImageDraw.Draw(im)
    d.rectangle((2, 2, 13, 13), outline=(30, 33, 38), fill=(50, 55, 62))
    d.ellipse((4, 4, 6, 6), fill=(96, 224, 128))       # 绿灯
    d.ellipse((4, 9, 6, 11), fill=(232, 176, 64))      # 琥珀灯
    d.line((8, 5, 12, 5), fill=(96, 224, 128))
    d.line((8, 10, 11, 10), fill=(232, 176, 64))
    d.line((9, 7, 9, 12), fill=(150, 158, 168))        # 拨杆槽
    d.point((9, 8), fill=(226, 232, 240))
    return im


def box(f, t, tex, faces=("north", "south", "east", "west", "up", "down"), no_down=False):
    """no_down：坐在实心上的元素不生成 down 面 —— 与下方实体的 up 面共面（同向法线）
    是 Z-fighting 源，而且这面本来就永远看不见（check_model_zfight.py 会盯着）。"""
    if no_down:
        faces = tuple(s for s in faces if s != "down")
    return {"from": f, "to": t,
            "faces": {side: {"texture": "#%s" % tex} for side in faces}}


def build_model():
    e = []
    # ── 安装底板：全尺寸落地件（seal_base 会挑它做封底，弹药箱就不会被撑到 0~16） ──
    e.append(box([0, 0, 0], [16, 1, 16], "gm_dark"))
    # ── 军械基座：弹药箱体 + 铆钉面（坐在底板上，四边各留 1.5 的底板外露） ──
    e.append(box([1.5, 1, 1.5], [14.5, 4.5, 14.5], "gm_rivet", no_down=True))
    e.append(box([2, 4.5, 2], [14, 5.2, 14], "gm_dark", no_down=True))   # 台唇
    for x0, z0 in ((1.4, 1.4), (12.1, 1.4), (1.4, 12.1), (12.1, 12.1)):  # 四角黄铜包角
        e.append(box([x0, 1, z0], [x0 + 2.5, 4.9, z0 + 2.5], "brass_dark", no_down=True))
    # 正面（南）弹匣供料槽：黄铜框 + 深色内衬（凸出箱面 14.5 之外）
    e.append(box([4, 1.6, 14.4], [12, 3.6, 14.75], "brass"))
    e.append(box([4.6, 2.2, 14.45], [11.4, 3.0, 14.8], "gm_dark"))
    # 侧面通风槽（东西各一，凸出箱面）
    e.append(box([14.4, 1.6, 5], [14.75, 3.8, 11], "vent"))
    e.append(box([1.25, 1.6, 5], [1.6, 3.8, 11], "vent"))
    # 台唇正面的警示条
    e.append(box([4.5, 4.65, 13.9], [11.5, 5.05, 14.15], "stripe"))
    # ── 操作台面（缩进 2.2..13.8，黄铜包边做成「外套」：外沿 2.0/14.0 凸出台面 0.2，
    #    四条对口相接不交叠 —— v2.2 的包边贴着台面侧壁共面是可见 Z-fighting） ──
    e.append(box([2.2, 5.2, 2.2], [13.8, 6.6, 13.8], "gm", no_down=True))
    for f_, t_ in (([2.0, 6.3, 2.0], [14.0, 6.7, 3.0]),               # 北条
                   ([2.0, 6.3, 13.0], [14.0, 6.7, 14.0]),               # 南条
                   ([2.0, 6.3, 3.0], [3.0, 6.7, 13.0]),                 # 西条
                   ([13.0, 6.3, 3.0], [14.0, 6.7, 13.0])):              # 东条
        e.append(box(f_, t_, "brass", no_down=True))
    # 控制面板（台面前缘西侧；south 13.9 与南包边 14.0 / 台面 13.8 各错开一个平面）
    e.append(box([2.6, 6.5, 10.4], [7.8, 6.8, 13.7], "brass_dark", no_down=True))
    e.append(box([2.8, 6.6, 10.6], [7.6, 8.1, 13.9], "panel", no_down=True))
    # ── 幻想祭坛：符文石台阶 + 主柱 + 黄铜冠 ──
    e.append(box([4.5, 6.6, 3.6], [11.5, 7.7, 10.6], "stone_rune", no_down=True))
    e.append(box([5.5, 7.7, 4.6], [10.5, 9.9, 9.6], "stone_rune", no_down=True))
    e.append(box([5.2, 9.9, 4.3], [10.8, 10.6, 9.9], "brass", no_down=True))
    # 四角小石柱 + 黄铜柱头
    for x0, z0 in ((5.4, 4.5), (9.6, 4.5), (5.4, 8.7), (9.6, 8.7)):
        e.append(box([x0, 10.6, z0], [x0 + 1, 13.2, z0 + 1], "stone_rune",
                     ("north", "south", "east", "west", "up")))
    for x0, z0 in ((5.2, 4.3), (9.4, 4.3), (5.2, 8.5), (9.4, 8.5)):
        e.append(box([x0, 13.2, z0], [x0 + 1.4, 13.9, z0 + 1.4], "brass", no_down=True))
    # ── 黄铜符文笼：下环 + 四立柱 + 上环 + 顶尖 ──
    for f_, t_ in (([5.0, 13.9, 4.8], [11.0, 14.3, 5.5]),
                   ([5.0, 13.9, 9.4], [11.0, 14.3, 10.1]),
                   ([5.0, 13.9, 5.5], [5.7, 14.3, 9.4]),
                   ([10.3, 13.9, 5.5], [11.0, 14.3, 9.4])):
        e.append(box(f_, t_, "brass"))
    for x0, z0 in ((5.0, 4.8), (10.3, 4.8), (5.0, 9.4), (10.3, 9.4)):
        e.append(box([x0, 14.3, z0], [x0 + 0.7, 16.9, z0 + 0.7], "brass_dark"))
    for f_, t_ in (([5.0, 16.9, 4.8], [11.0, 17.3, 5.5]),
                   ([5.0, 16.9, 9.4], [11.0, 17.3, 10.1]),
                   ([5.0, 16.9, 5.5], [5.7, 17.3, 9.4]),
                   ([10.3, 16.9, 5.5], [11.0, 17.3, 9.4])):
        e.append(box(f_, t_, "brass"))
    # 顶尖与水晶上尖**不重叠**：尖到 17.3 为止，顶尖从 17.3 起（对面法线相接，
    # 四侧留 0.4 间隙 —— v2.1 的频闪就是这两件 y 共面 + 侧距 0.1 的 Z-fighting）
    e.append(box([7.1, 17.3, 6.9], [8.9, 18.4, 8.7], "brass_dark"))
    # ── 中央元素水晶（双锥）：下尖 + 身 + 上尖 ──
    e.append(box([7.3, 12.4, 7.1], [8.7, 13.9, 8.5], "crystal"))
    e.append(box([6.2, 13.9, 6.0], [9.8, 16.8, 9.2], "crystal"))
    e.append(box([7.5, 16.8, 7.3], [8.5, 17.3, 8.3], "crystal"))
    return {"texture_size": [16, 16],
            "textures": {
                "gm": "element_alchemy:block/gm",
                "gm_dark": "element_alchemy:block/gm_dark",
                "gm_rivet": "element_alchemy:block/gm_rivet",
                "vent": "element_alchemy:block/vent",
                "stripe": "element_alchemy:block/stripe",
                "brass": "element_alchemy:block/brass",
                "brass_dark": "element_alchemy:block/brass_dark",
                "stone_rune": "element_alchemy:block/stone_rune",
                "crystal": "element_alchemy:block/crystal",
                "panel": "element_alchemy:block/panel",
                "particle": "element_alchemy:block/gm",
            },
            "elements": e}


def main():
    os.makedirs(TEX_DIR, exist_ok=True)
    for name, fn in (("gm", tex_gunmetal), ("gm_dark", tex_gunmetal_dark),
                     ("gm_rivet", tex_gunmetal_rivet), ("vent", tex_vent),
                     ("stripe", tex_stripe), ("brass", tex_brass),
                     ("brass_dark", tex_brass_dark), ("stone_rune", tex_stone_rune),
                     ("crystal", tex_crystal), ("panel", tex_panel)):
        fn().save(os.path.join(TEX_DIR, name + ".png"))
    with io.open(MODEL_PATH, "w", encoding="utf-8", newline="\n") as f:
        json.dump(build_model(), f, ensure_ascii=False, indent=2)
        f.write("\n")
    print("textures + model written:", MODEL_PATH)


if __name__ == "__main__":
    main()
