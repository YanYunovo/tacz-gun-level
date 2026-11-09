"""把芯片渲染图派生成战术芯片的通用物品贴图 + 各芯片/经济件的物品模型。

源图自带 alpha（背景已抠掉），但外圈还有一层很淡的辉光：按「alpha 非零」裁边会把辉光一起
框进来，本体就只剩画面一半多点（47x35 / 64），进游戏放大后特别糊。所以这里按 alpha 阈值
裁到本体再留一点边，出图给到 128 —— 第一人称手持会把物品图放大到上百像素，64 会被线性过滤抹平。
同品级的战术芯片共用一张图，区分靠物品名和 tooltip，见 Chip 枚举。

模型清单全部从枚举读：芯片按 Chip 的常量（连品级一起读，决定引哪张贴图），经济件（随机包/
破碎件/自选包）按 ChipTier 的常量，所以新增一颗芯片或一档品级都不用回来改这张表 —— 迅雷之音
那次就是漏在手写表外头。对应贴图得先拷进 resources（蓝/紫那几张是黑底渲染图，走
tools/chip_icon_keying.py 抠底），缺图直接报错，免得进游戏变成紫黑格。

用法：python tools/make_chip_texture.py
输出：textures/item/tactical_chip_gold.png、models/item/<物品 id>.json
"""
import json
import os
import pathlib
import re

import numpy as np
from PIL import Image, ImageFilter

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parent
OTHER = ROOT.parent / "tacz-gun-level-forge"
SRC = ROOT / "tools" / "chip_assets" / "tactical_chip_source.png"
# 品级 -> 贴图文件名。金芯片这张由本脚本从 alpha 源图派生；
# 蓝/紫那两张是黑底渲染图，走 tools/chip_icon_keying.py 抠底后手工拷进来（本脚本只负责发模型）。
TIER_TEXTURE = {"GOLD": "tactical_chip_gold", "BLUE": "tactical_chip_blue", "PURPLE": "tactical_chip_purple"}
ASSETS = pathlib.Path("src/main/resources/assets/tacz_gun_level")
OUT_TEX = ROOT / ASSETS / "textures/item"
OUT_MODEL = ROOT / ASSETS / "models/item"
OTHER_OUT_TEX = OTHER / ASSETS / "textures/item"
OTHER_OUT_MODEL = OTHER / ASSETS / "models/item"
JAVA = ROOT / "src/main/java/com/eternal/gunlevel/effect"
SIZE = 128
# 低于这个 alpha 的算辉光：裁边时不进包围盒，出图后直接清成透明
SOLID_ALPHA = 40
FRINGE_ALPHA = 24
MARGIN_RATIO = 0.02


def chip_models():
    """芯片模型：物品 id 带品质前缀，贴图跟着它自己的品级走。
    （2026-10-24 曾给金芯片逐颗上过专属徽章贴图，实测效果不佳已回退 —— 用户后续会自己画，
    合成管线保留在 tools/make_gold_emblems.py，届时把 chip_models 改回逐颗指向即可。）"""
    src = open(os.path.join(JAVA, "Chip.java"), encoding="utf-8").read()
    body = src[src.index("public enum Chip"):]
    body = body[:body.index("public String displayName")]
    # 连品级一起读出来：每个品级一张贴图，模型得知道自己该引哪张
    return {("%s_tactical_chip_%s" % (tier.lower(), name.lower())): TIER_TEXTURE[tier]
            for name, tier in re.findall(r"^\t([A-Z][A-Z0-9_]+)\(ChipTier\.(\w+)\)[,;]$", body, re.M)}


def economy_models():
    """经济件模型：每个品级三件，文件名与 ChipTier 的三个 id 方法一一对应"""
    src = open(os.path.join(JAVA, "ChipTier.java"), encoding="utf-8").read()
    body = src[src.index("public enum ChipTier"):]
    body = body[:body.index("public String id()")]
    out = {}
    for tier in (n.lower() for n in re.findall(r"^\t([A-Z][A-Z0-9_]+)[,;]$", body, re.M)):
        out["random_%s_chip" % tier] = "random_%s_chip" % tier
        out["broken_%s_chip" % tier] = "broken_%s_chip" % tier
        # 自选包还没有专门的美术资源，先借用随机包那张
        out["%s_chip_pack" % tier] = "random_%s_chip" % tier
    return out


def write_model(item_id, texture):
    if not os.path.exists(os.path.join(str(OUT_TEX), texture + ".png")):
        raise SystemExit("贴图缺失：textures/item/%s.png（%s 的模型要引它）" % (texture, item_id))
    model = {"parent": "minecraft:item/generated",
             "textures": {"layer0": "tacz_gun_level:item/" + texture}}
    paths = []
    for out_model in (OUT_MODEL, OTHER_OUT_MODEL):
        path = out_model / (item_id + ".json")
        path.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")
        paths.append(path)
    return paths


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
    for directory in (OUT_TEX, OUT_MODEL, OTHER_OUT_TEX, OTHER_OUT_MODEL):
        directory.mkdir(parents=True, exist_ok=True)
    canvas = crop_to_body(Image.open(SRC).convert("RGBA"))
    tex = canvas.resize((SIZE, SIZE), Image.LANCZOS)
    tex = tex.filter(ImageFilter.UnsharpMask(radius=max(1, SIZE // 64), percent=110, threshold=2))
    arr = np.array(tex)
    arr[..., 3][arr[..., 3] < FRINGE_ALPHA] = 0
    image = Image.fromarray(arr, "RGBA")
    tex_path = OUT_TEX / (TIER_TEXTURE["GOLD"] + ".png")
    image.save(tex_path)
    other_tex_path = OTHER_OUT_TEX / (TIER_TEXTURE["GOLD"] + ".png")
    image.save(other_tex_path)
    print("写出 %s / %s（%dx%d，本体占画面 %.0f%%）"
          % (tex_path, other_tex_path, SIZE, SIZE, (arr[..., 3] > 16).mean() * 100))

    for item_id, texture in sorted({**chip_models(), **economy_models()}.items()):
        for path in write_model(item_id, texture):
            print("写出 %s" % path)


if __name__ == "__main__":
    main()
