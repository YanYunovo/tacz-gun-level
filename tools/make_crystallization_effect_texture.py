"""生成结晶（岩）状态效果图标：32x32，琥珀底 + 一颗金心（结晶发的就是金心吸收）。

用法：python tools/make_crystallization_effect_texture.py
输出：src/main/resources/assets/tacz_gun_level/textures/mob_effect/crystallization.png
"""
import os

from PIL import Image, ImageDraw

OUT_DIR = os.path.join("src", "main", "resources", "assets",
                       "tacz_gun_level", "textures", "mob_effect")
SIZE = 32
BASE = (176, 128, 44, 255)        # 琥珀底
RIM = (110, 78, 24, 255)          # 外圈
HEART = (250, 214, 96, 255)       # 金心
HEART_EDGE = (196, 150, 40, 255)


def main():
    # 4 倍超采样再缩回去，心的弧线不锯齿
    s = 4
    im = Image.new("RGBA", (SIZE * s, SIZE * s), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    c, r = SIZE * s / 2, SIZE * s * 0.44
    d.ellipse((c - r, c - r, c + r, c + r), fill=BASE, outline=RIM, width=2 * s)

    ox, oy = c, c - 1.6 * s
    lobe = 4.6 * s
    d.ellipse((ox - 4.2 * s - lobe, oy - 2.4 * s - lobe,
               ox - 4.2 * s + lobe, oy - 2.4 * s + lobe), fill=HEART)
    d.ellipse((ox + 4.2 * s - lobe, oy - 2.4 * s - lobe,
               ox + 4.2 * s + lobe, oy - 2.4 * s + lobe), fill=HEART)
    d.polygon([(ox - 8.6 * s, oy - 0.4 * s), (ox + 8.6 * s, oy - 0.4 * s),
               (ox, oy + 9.4 * s)], fill=HEART)
    # 描边：两个瓣的上沿 + 底部尖角，叠在多边形外面
    d.line([(ox - 8.6 * s, oy - 0.6 * s), (ox, oy + 9.4 * s)], fill=HEART_EDGE, width=s)
    d.line([(ox + 8.6 * s, oy - 0.6 * s), (ox, oy + 9.4 * s)], fill=HEART_EDGE, width=s)

    im = im.resize((SIZE, SIZE), Image.LANCZOS)
    os.makedirs(OUT_DIR, exist_ok=True)
    path = os.path.join(OUT_DIR, "crystallization.png")
    im.save(path)
    print("写出", path)


if __name__ == "__main__":
    main()
