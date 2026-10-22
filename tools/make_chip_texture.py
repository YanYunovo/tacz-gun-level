"""把芯片渲染图派生成战术芯片的通用物品贴图 + 各芯片的物品模型。

源图自带 alpha（背景已抠掉），但外圈还有一层很淡的辉光：按「alpha 非零」裁边会把辉光一起
框进来，本体就只剩画面一半多点（47x35 / 64），进游戏放大后特别糊。所以这里按 alpha 阈值
裁到本体再留一点边，出图给到 128 —— 第一人称手持会把物品图放大到上百像素，64 会被线性过滤抹平。
所有战术芯片共用这一张图，区分靠物品名和 tooltip，见 Chip 枚举。

用法：python tools/make_chip_texture.py
输出：textures/item/tactical_chip.png、models/item/<chip id>.json
"""
import json
import os
import re

import numpy as np
from PIL import Image, ImageFilter

SRC = os.path.join("tools", "chip_assets", "tactical_chip_source.png")
# 品级 -> 贴图文件名。金芯片这张由本脚本从 alpha 源图派生；
# 蓝/紫那两张是黑底渲染图，走 tools/chip_icon_keying.py 抠底后手工拷进来（本脚本只负责发模型）。
TIER_TEXTURE = {"GOLD": "tactical_chip_gold", "BLUE": "tactical_chip_blue", "PURPLE": "tactical_chip_purple"}
ASSETS = os.path.join("src", "main", "resources", "assets", "tacz_gun_level")
OUT_TEX = os.path.join(ASSETS, "textures", "item")
OUT_MODEL = os.path.join(ASSETS, "models", "item")
CHIP_ENUM = os.path.join("src", "main", "java", "com", "eternal", "gunlevel",
                         "effect", "Chip.java")
SIZE = 128
# 低于这个 alpha 的算辉光：裁边时不进包围盒，出图后直接清成透明
SOLID_ALPHA = 40
FRINGE_ALPHA = 24
MARGIN_RATIO = 0.02


def chip_models():
    """物品模型清单直接从 Chip 枚举读，别手写一张表（迅雷之音那次就漏在表外了）"""
    with open(CHIP_ENUM, encoding="utf-8") as f:
        src = f.read()
    body = src[src.index("public enum Chip"):]
    body = body[:body.index("public String displayName")]
    # 连品级一起读出来：每个品级一张贴图，模型得知道自己该引哪张
    return {("tactical_chip_" + name.lower()): TIER_TEXTURE[tier]
            for name, tier in re.findall(r"^\t([A-Z][A-Z0-9_]+)\(ChipTier\.(\w+)\)[,;]$", body, re.M)}


def crop_to_body(im):
    """按 alpha 阈值裁到本体，补一圈小边再补成正方形（长边贴边、短边居中留白）"""
    alpha = np.array(im.split()[3])
    mask = alpha >= SOLID_ALPHA
    if not mask.any():
        raise SystemExit("源图没有实心像素，SOLID_ALPHA 给高了")
    ys, xs = np.nonzero(mask)
    body = im.crop((int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1))
    margin = max(1, round(max(body.size) * MARGIN_RATIO))
    padded = Image.new("RGBA", (body.size[0] + margin * 2, body.size[1] + margin * 2),
                       (0, 0, 0, 0))
    padded.paste(body, (margin, margin), body)
    side = max(padded.size)
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(padded, ((side - padded.size[0]) // 2, (side - padded.size[1]) // 2), padded)
    return canvas


def main():
    os.makedirs(OUT_TEX, exist_ok=True)
    os.makedirs(OUT_MODEL, exist_ok=True)
    canvas = crop_to_body(Image.open(SRC).convert("RGBA"))
    tex = canvas.resize((SIZE, SIZE), Image.LANCZOS)
    tex = tex.filter(ImageFilter.UnsharpMask(radius=max(1, SIZE // 64), percent=110, threshold=2))
    arr = np.array(tex)
    arr[..., 3][arr[..., 3] < FRINGE_ALPHA] = 0
    tex_path = os.path.join(OUT_TEX, TIER_TEXTURE["GOLD"] + ".png")
    Image.fromarray(arr, "RGBA").save(tex_path)
    print("写出 %s（%dx%d，本体占画面 %.0f%%）"
          % (tex_path, SIZE, SIZE, (arr[..., 3] > 16).mean() * 100))

    for item_id, texture in chip_models().items():
        model = {"parent": "minecraft:item/generated",
                 "textures": {"layer0": "tacz_gun_level:item/" + texture}}
        path = os.path.join(OUT_MODEL, item_id + ".json")
        with open(path, "w", encoding="utf-8") as f:
            json.dump(model, f, indent=2)
            f.write("\n")
        print("写出 %s" % path)


if __name__ == "__main__":
    main()
