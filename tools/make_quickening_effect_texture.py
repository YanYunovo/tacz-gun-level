"""生成激化（雷+草）状态效果图标：32x32，绿色底 + 亮黄绿闪电。

用法：python tools/make_quickening_effect_texture.py
输出：src/main/resources/assets/tacz_gun_level/textures/mob_effect/quickening.png
"""
import os

from PIL import Image, ImageDraw

OUT_DIR = os.path.join("src", "main", "resources", "assets",
                       "tacz_gun_level", "textures", "mob_effect")
SIZE = 32
BASE = (74, 120, 44, 255)        # 草绿底
RIM = (44, 74, 28, 255)          # 外圈
BOLT = (206, 240, 96, 255)       # 激化的亮黄绿
BOLT_EDGE = (120, 158, 40, 255)


def main():
    # 4 倍超采样后缩回去，斜边不会锯齿
    s = 4
    im = Image.new("RGBA", (SIZE * s, SIZE * s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    c, r = SIZE * s / 2, SIZE * s * 0.44
    d.ellipse((c - r, c - r, c + r, c + r), fill=BASE, outline=RIM, width=2 * s)
    # 闪电：三段折线，画成多边形
    bolt = [(-3, -11), (5, -11), (1, -2), (7, -2), (-4, 12), (-1, 2), (-7, 2)]
    pts = [(c + x * s, c + y * s) for x, y in bolt]
    d.polygon(pts, fill=BOLT, outline=BOLT_EDGE, width=s)
    im = im.resize((SIZE, SIZE), Image.LANCZOS)
    os.makedirs(OUT_DIR, exist_ok=True)
    path = os.path.join(OUT_DIR, "quickening.png")
    im.save(path)
    print("写出", path)


if __name__ == "__main__":
    main()
