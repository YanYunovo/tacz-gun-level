# -*- coding: utf-8 -*-
"""金芯片专属徽章设计（样品阶段，不写进游戏）。

思路（用户定的）：金色芯片身体完全不动，只把中央屏幕区那条亮芯替换成每颗芯片的专属图案。
- 徽章统一「荧青辉光」双色 + 暗描边，与原亮芯同族，读起来是一套；
- 图形画在 32x20 的逻辑像素网格上，最近邻放大进屏幕区（x47..85, y49..75），保持像素味；
- 屏幕底先重置成暗蓝渐变（抹掉原亮芯），再叠徽章 + 一圈柔光。

产出：ui_assets/_gold_emblems_preview.png（13 颗，4 列，带中文名标签，2 倍展示）。
"""
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
BASE = Image.open(os.path.join(HERE, "..", "src", "main", "resources",
                               "assets", "tacz_gun_level", "textures", "item",
                               "tactical_chip_gold.png")).convert("RGBA")

# 屏幕区（128 贴图坐标系，泛洪探测的结果各留 3px 边）
SX0, SY0, SX1, SY1 = 47, 49, 85, 75
CX, CY = (SX0 + SX1) // 2, (SY0 + SY1) // 2

CORE = (208, 246, 255, 255)    # 亮芯
MID = (124, 216, 242, 255)     # 中间调
DIM = (44, 108, 132, 255)      # 暗描边
GLOW = (94, 190, 226)

CHIPS = [
    ("chain_crit", "连环暴击"), ("armor_break", "破甲强攻"), ("high_mag", "高能弹匣"),
    ("aurora", "极光追击"), ("barrage", "强击连发"), ("momentum", "势如破竹"),
    ("crystal_summon", "凝晶召唤"), ("purify_domain", "净化领域"), ("wind_blessing", "灵风之祝"),
    ("thunder_voice", "迅雷之音"), ("fervor", "愈战愈勇"), ("flame_roar", "烈焰咆哮"),
    ("hunting_moment", "狩猎时刻"),
]


class Grid:
    """19x13 逻辑像素画布（2 倍放大后正好填满 39x27 的屏幕区），三级颜色 + 空。"""

    W, H = 19, 13

    def __init__(self):
        self.px = {}

    def put(self, x, y, c):
        if 0 <= x < self.W and 0 <= y < self.H:
            self.px[(x, y)] = c

    def line(self, x0, y0, x1, y1, c):
        n = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(n + 1):
            self.put(round(x0 + (x1 - x0) * i / n) if n else x0,
                     round(y0 + (y1 - y0) * i / n) if n else y0, c)

    def rect(self, x0, y0, x1, y1, c, fill=False):
        if fill:
            for y in range(y0, y1 + 1):
                for x in range(x0, x1 + 1):
                    self.put(x, y, c)
        else:
            self.line(x0, y0, x1, y0, c)
            self.line(x0, y1, x1, y1, c)
            self.line(x0, y0, x0, y1, c)
            self.line(x1, y0, x1, y1, c)

    def disc(self, cx, cy, r, c, fill=False):
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                d2 = (x - cx) ** 2 + (y - cy) ** 2
                if fill and d2 <= r * r or not fill and d2 <= r * r and d2 >= (r - 1.2) ** 2:
                    self.put(x, y, c)

    def ring(self, cx, cy, r, c):
        for t in range(64):
            import math
            a = t * math.pi / 32
            self.put(round(cx + r * math.cos(a)), round(cy + r * math.sin(a)), c)

    def sparkle(self, cx, cy, r, c_core=CORE, c_mid=MID):
        """四芒星：竖横两根 + 中心亮点"""
        for i in range(-r, r + 1):
            self.put(cx, cy + i, c_core if abs(i) < 2 else c_mid)
            self.put(cx + i, cy, c_core if abs(i) < 2 else c_mid)
        self.put(cx, cy, c_core)
        for dx, dy in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            self.put(cx + dx, cy + dy, c_mid)

    def image(self):
        im = Image.new("RGBA", (self.W, self.H), (0, 0, 0, 0))
        for (x, y), c in self.px.items():
            im.putpixel((x, y), c)
        return im


def emblems():
    import math
    e = {}

    g = Grid()
    g.sparkle(5, 4, 4)
    g.sparkle(14, 8, 2)
    g.line(10, 6, 12, 7, DIM)
    e["chain_crit"] = g

    g = Grid()
    g.rect(5, 1, 13, 9, MID)
    g.line(5, 10, 9, 12, MID)
    g.line(9, 12, 13, 10, MID)
    g.line(7, 1, 12, 10, CORE)             # 斜向裂纹
    g.line(8, 1, 13, 10, CORE)
    e["armor_break"] = g

    g = Grid()
    g.rect(7, 2, 11, 12, MID)
    for yy in (5, 8, 11):
        g.line(8, yy, 10, yy, CORE)
    g.line(9, 0, 8, 2, CORE)               # 匣顶小闪电
    g.line(9, 0, 10, 2, CORE)
    e["high_mag"] = g

    g = Grid()
    for r, c in ((8, DIM), (5, MID), (2, CORE)):
        for t in range(-80, -15, 3):
            a = math.radians(t)
            g.put(round(9 + r * math.cos(a)), round(12 + r * math.sin(a) * 0.8), c)
    e["aurora"] = g

    g = Grid()
    for i, x0 in enumerate((2, 7, 12)):
        w = 2 + i
        g.line(x0, 6 - w, x0 + w, 6, CORE if i == 2 else MID)
        g.line(x0 + w, 6, x0, 6 + w, CORE if i == 2 else MID)
    e["barrage"] = g

    g = Grid()
    g.rect(8, 1, 10, 11, CORE, fill=True)
    for yy in (5, 9):                      # 两个竹节
        g.line(6, yy, 12, yy, DIM)
        g.line(6, yy - 1, 12, yy - 1, MID)
    g.line(4, 2, 6, 3, MID)                # 破口斜枝
    g.line(12, 6, 14, 7, MID)
    e["momentum"] = g

    g = Grid()
    pts = [(9, 0), (15, 3), (15, 9), (9, 12), (3, 9), (3, 3)]
    for i in range(6):
        g.line(*pts[i], *pts[(i + 1) % 6], MID)
    g.line(9, 0, 9, 12, DIM)
    g.put(9, 6, CORE)
    e["crystal_summon"] = g

    g = Grid()
    g.ring(9, 6, 4, MID)
    g.put(9, 4, CORE)
    g.put(9, 8, CORE)
    g.put(7, 6, CORE)
    g.put(11, 6, CORE)
    g.put(9, 6, CORE)
    for dx, dy in ((0, -6), (0, 6), (-9, 0), (9, 0)):
        g.disc(9 + dx, 6 + dy, 1, DIM)
    e["purify_domain"] = g

    g = Grid()
    for k, yy in enumerate((3, 6, 9)):
        g.line(2 + k, yy, 11 + k, yy, MID)
        g.put(12 + k, yy - 1, CORE)
    e["wind_blessing"] = g

    g = Grid()
    g.line(11, 0, 6, 6, CORE)
    g.line(6, 6, 9, 6, CORE)
    g.line(9, 6, 6, 12, MID)
    g.line(6, 12, 12, 5, CORE)
    g.line(12, 5, 10, 5, MID)
    g.line(10, 5, 13, 0, MID)
    e["thunder_voice"] = g

    g = Grid()
    g.rect(4, 9, 5, 12, MID, fill=True)
    g.rect(8, 6, 9, 12, MID, fill=True)
    g.rect(12, 3, 13, 12, CORE, fill=True)
    g.line(12, 2, 12, 1, DIM)
    g.line(12, 2, 11, 1, DIM)
    g.line(12, 2, 13, 1, DIM)
    e["fervor"] = g

    g = Grid()
    g.line(9, 0, 5, 5, MID)
    g.line(5, 5, 5, 8, MID)
    g.line(5, 8, 9, 12, MID)
    g.line(9, 12, 13, 8, MID)
    g.line(13, 8, 13, 5, MID)
    g.line(13, 5, 9, 0, MID)
    g.line(9, 4, 7, 8, CORE)
    g.line(7, 8, 9, 10, CORE)
    g.line(9, 10, 11, 8, CORE)
    g.line(11, 8, 9, 4, CORE)
    e["flame_roar"] = g

    g = Grid()
    g.ring(9, 6, 4, MID)
    g.line(9, 0, 9, 1, MID)
    g.line(9, 11, 9, 12, MID)
    g.line(0, 6, 1, 6, MID)
    g.line(17, 6, 18, 6, MID)
    g.put(9, 6, CORE)
    e["hunting_moment"] = g

    return e


def screen_mask():
    """真屏幕区的软蒙版。两步：
    ① 从屏幕内最暗的种子泛洪抓「非金色暗区」——亮芯（黄白）进不了这一步；
    ② 孔洞填充：从图像边界泛洪走「非蒙版」像素，走不到的地方（= 被暗屏包住的亮芯、
      黄色指示灯）全部并入蒙版 —— 屏幕内部一个像素都不能漏，不然原亮芯会原样露出来。
    最后收 2px 防咬金属斜面、羽化 1px。"""
    from collections import deque
    arr = np.array(BASE)
    H, W = arr.shape[:2]
    r, g, b = arr[..., 0].astype(int), arr[..., 1].astype(int), arr[..., 2].astype(int)
    goldness = r - b                      # 金壳 R≫B，暗屏不满足
    alpha = arr[..., 3]
    ok = (goldness < 60) & (alpha > 120)
    box = np.zeros((H, W), bool)
    box[44:80, 40:90] = True
    lum = (r + g + b) / 3.0
    cand = ok & box & (lum < 70)
    if not cand.any():
        cand = ok & box
    seen = np.zeros((H, W), bool)
    q = deque(map(tuple, np.argwhere(cand)))
    for s in np.argwhere(cand):
        seen[tuple(s)] = True
    while q:
        y, x = q.popleft()
        for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            ny, nx = y + dy, x + dx
            if 0 <= ny < H and 0 <= nx < W and not seen[ny, nx] and ok[ny, nx]:
                seen[ny, nx] = True
                q.append((ny, nx))
    # 孔洞填充：从边界走非蒙版，走不到的 = 蒙版内部被包住的口袋（亮芯/黄灯）
    outside = np.zeros((H, W), bool)
    q = deque([(0, 0)])
    outside[0, 0] = True
    while q:
        y, x = q.popleft()
        for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            ny, nx = y + dy, x + dx
            if 0 <= ny < H and 0 <= nx < W and not outside[ny, nx] and not seen[ny, nx]:
                outside[ny, nx] = True
                q.append((ny, nx))
    m = ~outside
    m &= alpha > 120
    for _ in range(2):                    # 收 2px：别咬到金属斜面
        m = _erode(m)
    mask = Image.fromarray((m * 255).astype(np.uint8), "L")
    return mask.filter(ImageFilter.GaussianBlur(1.0))


def _dilate(m):
    return m | np.roll(m, 1, 0) | np.roll(m, -1, 0) | np.roll(m, 1, 1) | np.roll(m, -1, 1)


def _erode(m):
    return m & np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1)


def compose(name, grid, mask):
    """把徽章「烙」进屏幕而不是「贴」上去：
    ① 屏幕底：原像素亮度先钳到 64（原亮芯那条近白的条纹被压平、彻底消失），
       只留斜面与屏幕本体的渐变，再压暗 + 微蓝；
    ② 徽章像素 = 徽章颜色 × 钳制后亮度的归一化 —— 光照继承的是斜面渐变而不是旧亮芯，
       不会再把那条条纹透过徽章显出来；
    ③ 徽章外缘加法辉光（屏幕发光感），全部限制在软蒙版内。"""
    im = BASE.copy()
    orig = np.array(im).astype(np.float32)
    marr = np.array(mask).astype(np.float32) / 255.0
    LUM_CAP = 64.0

    # ① 屏幕底：亮度钳制（杀亮芯条纹）→ 压暗 → 微蓝
    lum = orig[..., :3].mean(axis=2)
    compress = np.clip(lum, 0, LUM_CAP) / np.maximum(lum, 1.0)
    dark = orig[..., :3] * compress[..., None] * 0.8 + np.array([6, 10, 20], np.float32)
    out_rgb = orig[..., :3] * (1 - marr[..., None]) + dark * marr[..., None]
    clamped_lum = np.clip(lum, 0, LUM_CAP)

    # ② 徽章：19x13 → 2 倍 → 38x26，边缘轻柔化 0.4px（去贴纸感，保留像素味）
    emb = grid.image()
    big = emb.resize((Grid.W * 2, Grid.H * 2), Image.NEAREST).filter(
        ImageFilter.GaussianBlur(0.4))
    earr = np.array(big).astype(np.float32)
    ealpha = earr[..., 3] / 255.0
    # 徽章 38x26 居中于屏幕（x0=47..84, y0=49..74）
    x0, y0 = CX - Grid.W, CY - Grid.H
    h, w = earr.shape[:2]
    shade = 0.60 + 0.55 * (clamped_lum[y0:y0 + h, x0:x0 + w] / LUM_CAP)
    colored = earr[..., :3] * shade[..., None]
    patch = out_rgb[y0:y0 + h, x0:x0 + w]
    ea = (ealpha * marr[y0:y0 + h, x0:x0 + w])[..., None]
    out_rgb[y0:y0 + h, x0:x0 + w] = patch * (1 - ea) + np.clip(colored, 0, 255) * ea

    # ③ 加法辉光：徽章形状膨胀+模糊后按 30% 屏幕混合叠进去（只在蒙版内）
    glow_a = emb.filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.GaussianBlur(1.6))
    glow_a = glow_a.resize((w, h), Image.NEAREST)
    ga = (np.array(glow_a)[..., 3].astype(np.float32) / 255.0) * 0.30
    ga *= marr[y0:y0 + h, x0:x0 + w]
    tint = np.array(GLOW, np.float32)
    out_rgb[y0:y0 + h, x0:x0 + w] = 255 - (
            255 - np.clip(out_rgb[y0:y0 + h, x0:x0 + w], 0, 255)) * (
            1 - ga[..., None] * (tint / 255.0))

    out = np.dstack([np.clip(out_rgb, 0, 255), orig[..., 3]]).astype(np.uint8)
    return Image.fromarray(out, "RGBA")


def font(size):
    for f in ("msyh.ttc", "msyhbd.ttc", "simhei.ttf"):
        p = os.path.join(os.environ.get("WINDIR", r"C:\Windows"), "Fonts", f)
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()


def main():
    out_dir = os.path.join(HERE, "ui_assets")
    os.makedirs(out_dir, exist_ok=True)
    # 写进两个仓库的资源目录：金芯片逐颗专属贴图（模型由 make_chip_texture.py 指过来）
    res_dirs = [
        os.path.normpath(os.path.join(HERE, "..", "src", "main", "resources", "assets",
                                      "tacz_gun_level", "textures", "item")),
        os.path.normpath(os.path.join(HERE, "..", "..", "tacz-gun-level-forge",
                                      "src", "main", "resources", "assets",
                                      "tacz_gun_level", "textures", "item")),
    ]
    tiles = []
    mask = screen_mask()
    for key, label in CHIPS:
        im = compose(key, emblems()[key], mask)
        for res in res_dirs:
            im.save(os.path.join(res, "tactical_chip_%s.png" % key))
        im.save(os.path.join(out_dir, "_gold_%s.png" % key))
        tile = Image.new("RGBA", (140, 172), (24, 26, 32, 255))
        tile.paste(im, (6, 6), im)
        td = ImageDraw.Draw(tile)
        f = font(15)
        td.text((70, 140), label, font=f, fill=(235, 238, 243), anchor="mm")
        tiles.append(tile.convert("RGB"))
        print("wrote tactical_chip_%s.png (x%d repos)" % (key, len(res_dirs)))
    cols = 4
    rows = (len(tiles) + cols - 1) // cols
    pad = 10
    sheet = Image.new("RGB", (cols * 150 + pad * 2, rows * 182 + pad * 2), (14, 15, 18))
    for i, t in enumerate(tiles):
        sheet.paste(t, (pad + (i % cols) * 150 + 5, pad + (i // cols) * 182 + 5))
    sheet.save(os.path.join(out_dir, "_gold_emblems_preview.png"))
    print("saved ui_assets/_gold_emblems_preview.png")


if __name__ == "__main__":
    main()
