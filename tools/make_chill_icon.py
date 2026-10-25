# -*- coding: utf-8 -*-
"""凝寒状态效果的图标（textures/mob_effect/chill.png，16x16）：冰蓝六角雪花。"""
import math
import os

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
TARGETS = [
    os.path.normpath(os.path.join(HERE, "..", "src", "main", "resources", "assets",
                                  "tacz_gun_level", "textures", "mob_effect")),
    os.path.normpath(os.path.join(HERE, "..", "..", "tacz-gun-level-forge",
                                  "src", "main", "resources", "assets",
                                  "tacz_gun_level", "textures", "mob_effect")),
]
SIZE = 16
D = 8  # 圆心
CORE = (208, 240, 252, 255)
MID = (124, 200, 236, 255)
DIM = (66, 138, 176, 255)


def main():
    im = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # 六根冰晶主枝 + 短杈
    for k in range(6):
        a = math.pi / 3 * k
        dx, dy = math.cos(a), math.sin(a)
        for r in range(1, 7):
            x, y = D + round(dx * r), D + round(dy * r)
            d.point((x, y), fill=CORE if r < 4 else MID)
            if r in (3, 5):
                for sgn in (-1, 1):
                    bx = round(dx * r - dy * sgn * 1.6)
                    by = round(dy * r + dx * sgn * 1.6)
                    d.point((D + bx, D + by), fill=MID)
    d.ellipse((D - 1, D - 1, D + 1, D + 1), fill=CORE)
    for target in TARGETS:
        os.makedirs(target, exist_ok=True)
        im.save(os.path.join(target, "chill.png"))
        print("wrote", os.path.join(target, "chill.png"))


if __name__ == "__main__":
    main()
