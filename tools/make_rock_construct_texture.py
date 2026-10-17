"""岩元素造物皮肤：把原版僵尸的 64x32 UV 空间铺成泥土噪点。

僵尸模型用的是玩家那套 UV 布局（64x32），整张图必须填满：透明区域会变成看不见的手臂和腿。
输出 2 倍尺寸（128x64），第三人称拉近时不至于糊成一团。
"""
import os

import numpy as np
from PIL import Image

# 泥土那套棕色：主色 + 三个明暗变体，权重照原版 dirt.png 的观感来
PALETTE = [
    ((134, 96, 67), 0.44),
    ((125, 90, 62), 0.24),
    ((114, 84, 58), 0.20),
    ((150, 108, 75), 0.12),
]
UV = (64, 32)
SCALE = 2
SEED = 20261012
OUT = os.path.join("src", "main", "resources", "assets", "tacz_gun_level",
                   "textures", "entity", "rock_construct.png")


def main():
    rng = np.random.default_rng(SEED)
    colors = np.array([c for c, _ in PALETTE], dtype=np.uint8)
    weights = np.array([w for _, w in PALETTE], dtype=float)
    weights /= weights.sum()
    picked = rng.choice(len(PALETTE), size=(UV[1], UV[0]), p=weights)
    img = Image.fromarray(colors[picked], "RGB")
    img = img.resize((UV[0] * SCALE, UV[1] * SCALE), Image.NEAREST)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    img.save(OUT)
    print("wrote %s (%dx%d)" % (OUT, img.size[0], img.size[1]))


if __name__ == "__main__":
    main()
