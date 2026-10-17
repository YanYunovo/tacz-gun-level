"""从现有元素核芯贴图派生白色「空核芯」贴图（同一张素材，只把能量部分洗白）。

用法：python tools/make_empty_core_texture.py
输出：src/main/resources/assets/tacz_gun_level/textures/item/empty_core.png
"""
import os

from PIL import Image, ImageChops

IN = os.path.join("src", "main", "resources", "assets",
                  "tacz_gun_level", "textures", "item", "element_core_ice.png")
OUT = os.path.join("src", "main", "resources", "assets",
                   "tacz_gun_level", "textures", "item", "empty_core.png")

# 与 make_core_textures.py 一致的能量色相窗口（Pillow HSV 0-255）
HUE_MIN, HUE_MAX = 100, 178
SAT_MIN = 56
WHITE_SAT = 22  # 洗白后残留的极淡冷色，避免整块死白


def main():
    src = Image.open(IN).convert("RGBA")
    hsv = src.convert("RGB").convert("HSV")
    h, s, v = hsv.split()
    in_window = h.point(lambda x: 255 if HUE_MIN <= x <= HUE_MAX else 0)
    saturated = s.point(lambda x: 255 if x > SAT_MIN else 0)
    energy = ImageChops.darker(in_window, saturated)

    s2 = Image.composite(s.point(lambda x: WHITE_SAT), s, energy)
    v2 = Image.composite(v.point(lambda x: min(255, x + 70)), v, energy)
    rgb = Image.merge("HSV", (h, s2, v2)).convert("RGB")

    out = Image.merge("RGBA", (*rgb.split()[:3], src.split()[3]))
    out.save(OUT)
    print("写出", OUT)


if __name__ == "__main__":
    main()
