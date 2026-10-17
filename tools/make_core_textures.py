"""把新交付的绿幕核芯渲染图派生成 7 种元素核芯 + 空核芯物品贴图。

源素材（用户 2026-10-11 给的两张 1536x1024 绿幕渲染图）：
  tools/core_assets/element_core_fire_source.png  火核芯，能量色同时是其余六种的基准
  tools/core_assets/empty_core_source.png         空核芯（玻璃管里没有能量）

抠底用「绿超出红蓝的程度」全图判据，不用 tools/make_component_textures.py 那套边界泛洪：
空核芯的玻璃管内部和手柄孔透出的绿幕被几何包住了，从边框泛洪灌不进去，会在物品里留下绿块。
这两张物品本身都不含绿色，全图判据是安全的（组件 II 那种绿盘物品才必须泛洪）。

除火以外的六种只改能量色：按绝对色相窗口挑出等离子，金色卡扣、灰金属、白闪电芯、紫色指示灯都不动。
出图 128 而不是 64 —— 第一人称手持会把物品放大到上百像素，64 被线性过滤抹平就糊（芯片那次踩过）。

用法：python tools/make_core_textures.py [--preview]
输出：textures/item/element_core_<element>.png、textures/item/empty_core.png
"""
import os
import sys

import numpy as np
from PIL import Image, ImageFilter

SRC_DIR = os.path.join("tools", "core_assets")
FIRE_SRC = os.path.join(SRC_DIR, "element_core_fire_source.png")
EMPTY_SRC = os.path.join(SRC_DIR, "empty_core_source.png")
ASSETS = os.path.join("src", "main", "resources", "assets", "tacz_gun_level")
OUT_TEX = os.path.join(ASSETS, "textures", "item")
SIZE = 128

# 绿幕判据：绿超出红蓝最大值的幅度 <= OPAQUE_OVER 完全不透明，>= CLEAR_OVER 完全透明
OPAQUE_OVER = 8
CLEAR_OVER = 60
# 抠完压绿边：绿色通道最多比红蓝最大值高这么多，避免物品轮廓带一圈荧光绿
DESPILL_HEADROOM = 24

# 裁边：alpha 低于这个值的算外圈辉光，不进包围盒（否则本体又被白缩一档）
SOLID_ALPHA = 40
FRINGE_ALPHA = 24
MARGIN_RATIO = 0.02
# 半透明边缘往附近不透明像素的颜色靠多少：抠完绿后轮廓上会留一圈绿/品红杂点，
# 第一人称手持放大后就是沿边的彩色麻点
DEFRINGE = 0.8

# 能量掩码按**绝对色相窗口**算，不是「距基准色相多远」：素材里等离子占色相 0-27（深红到黄），
# 金色五金（卡扣/手柄框/顶钮）占 28-44，两段是挨着的，窗口必须硬切在 26-33 之间。
# 早先按「距基准色相」算，基准取的是最亮等离子中位色相（实测 25），结果整段金扣都被算进能量、
# 而深红那半管等离子权重不够，水版出来就是一根管上挂着红斑和金扣变蓝。
HUE_FULL = 26   # 色相 <= 这个值全是能量
HUE_NONE = 33   # 到这个值降为 0（色相 >128 的先折成负数，让 240-255 的深红和 0-27 连成一段）
# 只有够艳的像素才算能量：白闪电芯（低饱和）保持白色，灰金属不动
SAT_MIN = 36
SAT_MAX = 96
# 旋转的支点：源图等离子的代表色相，目标色相 - 它 = 整段等离子的旋转量
BASE_HUE = 14

# 目标能量色相（Pillow HSV 的 0-255：0 红 / 43 黄 / 85 绿 / 128 青 / 170 蓝 / 213 洋红）、
# 饱和度倍率、亮度倍率（风洗成发白的淡青，冰比水淡一档才分得开）
# 岩是棕色：色相往红里压一档（16）、饱和度收到 0.62，这样出来的才是土棕而不是琥珀金。
# 试过「整图褪色压暗」（连金色卡扣和白闪电芯一起收），确实更像泥，但用户 2026-10-11 说太暗了，
# 所以只动等离子、亮度回到和其他六色同一档。
ELEMENTS = {
    "fire": {},
    "water": {"hue": 156},
    "ice": {"hue": 152, "sat_scale": 0.58},
    "thunder": {"hue": 202},
    "grass": {"hue": 76},
    "wind": {"hue": 122, "sat_scale": 0.32},
    "rock": {"hue": 16, "sat_scale": 0.62, "val_scale": 0.62},
}

# 物品 quad 是正方形，素材里的核芯几乎横躺（长轴只抬 12°），转成 45° 斜置才填得满：
# 不转的话本体只占画面一半高，第一人称手持看着就像被压扁了一条（用户 2026-10-11 报的）。
# 顺时针转 33°，让握把落到右下、喷口朝左上。
ROTATE_DEG = -33


def key_green(path):
    """绿幕转 alpha + 压绿边，返回 RGBA"""
    arr = np.array(Image.open(path).convert("RGB")).astype(np.int16)
    r, g, b = arr[..., 0], arr[..., 1], arr[..., 2]
    # 一律转 int32 再算：int16 里 (60-243)*255 会溢出成负负得正，绿幕反而全不透明
    over = (g.astype(np.int32) - np.maximum(r, b))
    alpha = np.clip((CLEAR_OVER - over) * 255 // (CLEAR_OVER - OPAQUE_OVER), 0, 255)
    limit = np.maximum(r, b).astype(np.int32) + DESPILL_HEADROOM
    g2 = np.minimum(g, limit)
    out = np.dstack([r, g2, b, alpha]).astype(np.uint8)
    return Image.fromarray(out, "RGBA")


def trim(im):
    """按 alpha 包围盒裁（老接口，tools/make_component_textures.py 还在 import）"""
    box = im.split()[3].getbbox()
    return im.crop(box) if box else im


def crop_to_body(im):
    """按 alpha 阈值裁到本体，补一圈小边再补成正方形"""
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


def resize_rgba(im, size):
    """带 alpha 的缩放：先预乘再 LANCZOS，否则透明处的绿幕残留会被当成颜色拉进边缘"""
    arr = np.array(im).astype(np.float32)
    a = arr[..., 3:4] / 255.0
    prem = np.dstack([arr[..., :3] * a, arr[..., 3]])
    out = []
    for ch in range(4):
        plane = Image.fromarray(prem[..., ch].astype(np.uint8), "L")
        plane = plane.resize((size, size), Image.LANCZOS)
        out.append(np.array(plane).astype(np.float32))
    prem = np.dstack(out)
    alpha = prem[..., 3]
    # 反预乘：alpha 通道存的是 0-255，颜色分量是 rgb*alpha/255，所以除回来要再乘 255
    rgb = np.divide(prem[..., :3] * 255.0, alpha[..., None],
                    out=np.zeros_like(prem[..., :3]), where=(alpha > 0)[..., None])
    res = np.dstack([rgb, alpha]).astype(np.uint8)
    return Image.fromarray(res, "RGBA")


def defringe(im):
    """把半透明边缘像素的颜色拉向邻域里不透明像素的平均色，只动颜色不动 alpha"""
    arr = np.array(im).astype(np.float32)
    alpha = arr[..., 3]
    opaque = (alpha >= 250).astype(np.float32)
    rgb = arr[..., :3]
    num = np.zeros_like(rgb)
    den = np.zeros(alpha.shape, np.float32)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            num += np.roll(np.roll(rgb * opaque[..., None], dy, 0), dx, 1)
            den += np.roll(np.roll(opaque, dy, 0), dx, 1)
    mean = np.divide(num, den[..., None], out=np.zeros_like(num), where=(den > 0)[..., None])
    soft = ((alpha > 0) & (alpha < 250))[..., None]
    arr[..., :3] = np.where(soft, rgb * (1 - DEFRINGE) + mean * DEFRINGE, rgb)
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")


def energy_weight(h, s):
    """能量掩码：绝对色相窗口 x 饱和度斜坡。

    只有 248-255 那几档深红（色环上就接在 0 后面）折成负数并进窗口；
    紫色指示灯在 200-215，绝不能一起算成能量 —— 之前把「>128 全折」写进去，
    水/雷那版的指示灯会被转成绿色（色相 +142° 正好落在绿上）。
    """
    folded = np.where(h >= 248, h - 256, h)
    w = np.clip((HUE_NONE - folded) / (HUE_NONE - HUE_FULL), 0.0, 1.0)
    return w * np.clip((s - SAT_MIN) / (SAT_MAX - SAT_MIN), 0.0, 1.0)


def tint(im, hue, sat_scale, val_scale=1.0):
    """能量像素整体转到 hue、饱和度按 sat_scale 收、亮度按 val_scale 压，其余原样。

    权重是按像素**混色**（原色与全转色在 RGB 里插值），不是「转 w 倍角度」：
    按角度插值时半转的橙色会正好落在绿色上（橙 +75° = 绿），水/雷那版的
    喷口火星和卡扣亮边会冒出一堆脏绿。
    """
    if hue is None:
        return im
    arr = np.array(im)
    orig = arr[..., :3].astype(np.float32)
    hsv = np.array(Image.fromarray(arr[..., :3], "RGB").convert("HSV")).astype(np.float32)
    h, s, v = hsv[..., 0], hsv[..., 1], hsv[..., 2]
    w = energy_weight(h, s)
    delta = (hue - BASE_HUE) % 256
    if delta > 128:
        delta -= 256
    full = np.dstack([(h + delta) % 256, np.clip(s * sat_scale, 0, 255),
                      np.clip(v * val_scale, 0, 255)]).astype(np.uint8)
    full = np.array(Image.fromarray(full, "HSV").convert("RGB")).astype(np.float32)
    mixed = orig * (1.0 - w[..., None]) + full * w[..., None]
    res = np.dstack([mixed, arr[..., 3].astype(np.float32)]).astype(np.uint8)
    return Image.fromarray(res, "RGBA")


def rotate_rgba(im, deg):
    """按 deg 转（Pillow 正值是逆时针）。预乘再转，否则透明边的颜色会被当成黑/绿拉出暗晕"""
    if not deg:
        return im
    arr = np.array(im).astype(np.float32)
    a = arr[..., 3:4] / 255.0
    prem = np.dstack([arr[..., :3] * a, arr[..., 3]])
    planes = [Image.fromarray(prem[..., ch].astype(np.uint8), "L")
              .rotate(deg, resample=Image.BICUBIC, expand=True, fillcolor=0)
              for ch in range(4)]
    prem = np.dstack([np.array(p).astype(np.float32) for p in planes])
    alpha = prem[..., 3]
    rgb = np.divide(prem[..., :3] * 255.0, alpha[..., None],
                    out=np.zeros_like(prem[..., :3]), where=(alpha > 0)[..., None])
    return Image.fromarray(np.dstack([rgb, alpha]).astype(np.uint8), "RGBA")


def build(path, out_name, hue=None, sat_scale=1.0, val_scale=1.0):
    canvas = crop_to_body(rotate_rgba(key_green(path), ROTATE_DEG))
    tex = defringe(resize_rgba(canvas, SIZE))
    tex = tex.filter(ImageFilter.UnsharpMask(radius=2, percent=80, threshold=2))
    if hue is not None:
        tex = tint(tex, hue, sat_scale, val_scale)
    arr = np.array(tex)
    arr[..., 3][arr[..., 3] < FRINGE_ALPHA] = 0
    out = os.path.join(OUT_TEX, out_name)
    Image.fromarray(arr, "RGBA").save(out)
    print("写出 %s（本体占画面 %.0f%%）" % (out, (arr[..., 3] > 16).mean() * 100))


def preview():
    """把所有核芯铺在灰底上出一张对照图，方便直接看配色对不对"""
    names = ["element_core_%s.png" % e for e in ELEMENTS] + ["empty_core.png"]
    cell = SIZE + 12
    sheet = Image.new("RGB", (cell * 4, cell * 2), (96, 96, 96))
    for i, name in enumerate(names):
        im = Image.open(os.path.join(OUT_TEX, name)).convert("RGBA")
        bg = Image.new("RGBA", im.size, (96, 96, 96, 255))
        bg.alpha_composite(im)
        sheet.paste(bg.convert("RGB"), ((i % 4) * cell + 6, (i // 4) * cell + 6))
    out = os.path.join(SRC_DIR, "_preview.png")
    sheet.save(out)
    print("对照图", out)


def main():
    os.makedirs(OUT_TEX, exist_ok=True)
    for src, name in ((FIRE_SRC, "element_core_fire.png"), (EMPTY_SRC, "empty_core.png")):
        if not os.path.exists(src):
            raise SystemExit("缺少源素材 %s" % src)
    for element, cfg in ELEMENTS.items():
        build(FIRE_SRC, "element_core_%s.png" % element, **cfg)
    build(EMPTY_SRC, "empty_core.png")
    if "--preview" in sys.argv:
        preview()


if __name__ == "__main__":
    main()
