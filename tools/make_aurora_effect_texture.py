"""生成极光弹匣（战术芯片·极光追击）状态效果图标：32x32，深青底 + 两颗并排子弹。

两颗而不是一颗是因为这一匣的意义就是容量翻倍；进游戏只有 18 格大小，
所以形状要一眼能认：弹头三角 + 弹体方条，底缘另涂一色当抽壳勾。

用法：python tools/make_aurora_effect_texture.py
输出：src/main/resources/assets/tacz_gun_level/textures/mob_effect/aurora.png
"""
import os

from PIL import Image, ImageDraw

OUT_DIR = os.path.join("src", "main", "resources", "assets", "tacz_gun_level",
                       "textures", "mob_effect")
SIZE = 32
BASE = (26, 74, 82, 255)          # 深青底
RIM = (14, 44, 50, 255)
BODY = (150, 240, 228, 255)       # 极光青
BODY_EDGE = (74, 158, 152, 255)
RIM_BAND = (232, 250, 246, 255)   # 弹底的亮勾


def bullet(d, cx, top, w, h):
    """弹头三角接弹体方条，坐标已按超采样倍数放大"""
    shoulder = top + h * 0.34
    d.polygon([(cx - w / 2, shoulder), (cx + w / 2, shoulder), (cx, top)], fill=BODY)
    d.rectangle((cx - w / 2, shoulder, cx + w / 2, top + h), fill=BODY)
    d.rectangle((cx - w / 2, top + h * 0.86, cx + w / 2, top + h), fill=RIM_BAND)
    d.line([(cx - w / 2, top + h), (cx - w / 2, shoulder), (cx, top),
            (cx + w / 2, shoulder), (cx + w / 2, top + h)], fill=BODY_EDGE, width=2)


def main():
    s = 4
    im = Image.new("RGBA", (SIZE * s, SIZE * s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    c, r = SIZE * s / 2, SIZE * s * 0.44
    d.ellipse((c - r, c - r, c + r, c + r), fill=BASE, outline=RIM, width=2 * s)
    w, h = 5.0 * s, 17.0 * s
    gap = 7.0 * s
    # 左边那颗稍微矮一点、错开半个头，两颗并排才不会糊成一坨
    bullet(d, c - gap / 2, c - h * 0.44, w, h)
    bullet(d, c + gap / 2, c - h * 0.56, w, h)
    im = im.resize((SIZE, SIZE), Image.LANCZOS)
    os.makedirs(OUT_DIR, exist_ok=True)
    path = os.path.join(OUT_DIR, "aurora.png")
    im.save(path)
    print("写出", path)


if __name__ == "__main__":
    main()
