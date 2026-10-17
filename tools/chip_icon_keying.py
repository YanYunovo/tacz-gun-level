"""黑底渲染图 -> Minecraft 物品图标（边界泛洪抠黑底 + 腐蚀掉暗光晕边）。"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

MARK = (255, 0, 255)
FLOOD_THRESH = 26      # 与纯黑种子相差在此内的像素才算背景（本体最暗约 35+）
ERODE = 2              # 往里收几个像素，甩掉紧贴轮廓的暗色光晕带
EDGE_LUM0 = 18         # 边缘像素亮度低于此 -> 全透明
EDGE_LUM1 = 90         # 高于此 -> 不透明，中间线性过渡
SOLID_ALPHA = 40
FRINGE_ALPHA = 24
MARGIN_RATIO = 0.02
DEFRINGE = 0.8
SIZE = 128


def key_black(img):
    rgb = img.convert("RGB")
    w, h = rgb.size
    for seed in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1),
                 (w // 2, 0), (w // 2, h - 1), (0, h // 2), (w - 1, h // 2)):
        ImageDraw.floodfill(rgb, seed, MARK, thresh=FLOOD_THRESH)
    px = np.array(rgb).astype(np.int32)
    mark = (px[..., 0] == 255) & (px[..., 1] == 0) & (px[..., 2] == 255)
    mask = (~mark).astype(np.uint8) * 255
    return Image.fromarray(px.astype(np.uint8), "RGB"), mask


def erode(mask, r):
    a = np.array(mask) > 127
    out = a.copy()
    for dy in range(-r, r + 1):
        for dx in range(-r, r + 1):
            if dx * dx + dy * dy > r * r:
                continue
            out &= np.roll(np.roll(a, dy, axis=0), dx, axis=1)
    return (out.astype(np.uint8)) * 255


def feather(rgb, solid, inner):
    """只在轮廓那一圈按亮度铺开 alpha：暗的光晕残留变透明，本体内部一律保持实心。
    亮度钳位绝不能整张图用 —— 芯片本体就是深灰的，整图按亮度抠会把它自己啃穿。"""
    a = np.array(solid)
    inr = np.array(inner) > 127
    band = (a > 127) & ~inr
    lum = np.array(rgb.convert("L")).astype(np.int32)
    ramp = np.clip((lum - EDGE_LUM0) * 255 // (EDGE_LUM1 - EDGE_LUM0), 0, 255).astype(np.uint8)
    alpha = np.where(inr, np.uint8(255), np.where(band, ramp, np.uint8(0))).astype(np.uint8)
    out = rgb.convert("RGBA")
    out.putalpha(Image.fromarray(alpha, "L"))
    return out


def drop_small_blobs(img, min_ratio=0.0002):
    """只丢掉噪点那么大的碎块。破碎金芯片周围那些飞散的碎片是设计的一部分，
    不能按「只留最大连通块」处理，否则碎片全被删掉。"""
    alpha = np.array(img.split()[3])
    keep = alpha >= 128
    h, w = keep.shape
    seen = np.zeros_like(keep)
    limit = min_ratio * h * w
    out = np.zeros_like(keep)
    for sy in range(h):
        for sx in range(w):
            if seen[sy, sx] or not keep[sy, sx]:
                continue
            stack = [(sx, sy)]
            seen[sy, sx] = True
            blob = []
            while stack:
                cx, cy = stack.pop()
                blob.append((cx, cy))
                for ny in range(max(0, cy - 1), min(h, cy + 2)):
                    for nx in range(max(0, cx - 1), min(w, cx + 2)):
                        if keep[ny, nx] and not seen[ny, nx]:
                            seen[ny, nx] = True
                            stack.append((nx, ny))
            if len(blob) >= limit:
                for x, y in blob:
                    out[y, x] = True
    arr = np.array(img)
    arr[..., 3][~out] = 0
    return Image.fromarray(arr, "RGBA")


def crop_to_body(im):
    alpha = np.array(im.split()[3])
    m = alpha >= SOLID_ALPHA
    if not m.any():
        raise SystemExit("no solid pixels; threshold too high")
    ys, xs = np.nonzero(m)
    body = im.crop((int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1))
    margin = max(1, round(max(body.size) * MARGIN_RATIO))
    padded = Image.new("RGBA", (body.size[0] + margin * 2, body.size[1] + margin * 2), (0, 0, 0, 0))
    padded.paste(body, (margin, margin), body)
    side = max(padded.size)
    canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    canvas.paste(padded, ((side - padded.size[0]) // 2, (side - padded.size[1]) // 2), padded)
    return canvas


def resize_rgba(im, size):
    arr = np.array(im).astype(np.float32)
    a = arr[..., 3:4] / 255.0
    prem = np.dstack([arr[..., :3] * a, arr[..., 3]])
    planes = [np.array(Image.fromarray(prem[..., c].astype(np.uint8), "L").resize((size, size),
                                                                                 Image.LANCZOS)).astype(np.float32)
              for c in range(4)]
    prem = np.dstack(planes)
    alpha = prem[..., 3]
    rgb = np.divide(prem[..., :3] * 255.0, alpha[..., None], out=np.zeros_like(prem[..., :3]),
                    where=(alpha > 0)[..., None])
    return Image.fromarray(np.dstack([rgb, alpha]).astype(np.uint8), "RGBA")


def defringe(im):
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


def build(src):
    img = Image.open(src)
    rgb, mask = key_black(img)
    inner = erode(mask, ERODE)
    solid = drop_small_blobs(feather(rgb, Image.fromarray(mask, "L"), Image.fromarray(inner, "L")))
    tex = defringe(resize_rgba(crop_to_body(solid), SIZE))
    arr = np.array(tex)
    arr[..., 3][arr[..., 3] < FRINGE_ALPHA] = 0
    return Image.fromarray(arr, "RGBA")


def main():
    args = sys.argv[1:]
    pairs = []
    i = 0
    while i < len(args):
        pairs.append((args[i], args[i + 1]))
        i += 2
    os.makedirs("_chip_icons", exist_ok=True)
    icons = []
    for src, name in pairs:
        icon = build(os.path.abspath(src))
        path = os.path.join("_chip_icons", "%s.png" % name)
        icon.save(path)
        occ = (np.array(icon)[..., 3] > 16).mean() * 100
        print("wrote %s (body %.0f%% of frame)" % (path, occ))
        icons.append(icon)
    sheet = Image.new("RGB", (140 * len(icons), 140), (96, 96, 96))
    for n, icon in enumerate(icons):
        bg = Image.new("RGBA", icon.size, (96, 96, 96, 255))
        bg.alpha_composite(icon)
        sheet.paste(bg.convert("RGB"), (n * 140 + 6, 6))
    sheet.save(os.path.join("_chip_icons", "_preview.png"))
    print("preview _chip_icons/_preview.png")


if __name__ == "__main__":
    main()
