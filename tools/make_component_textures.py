"""从四格绿幕图派生 4 个升级组件的物品贴图。

底图是 2x2 排版：左上蓝=I、右上绿=II、左下紫=III、右下金=IV（等级按这个顺序排）。
抠图用「从边框泛洪」而不是 make_core_textures 里那套压绿通道的做法：
II 本身就是绿的，压绿会把整张图压成黑灰，只有把和背景连成一片的纯绿幕填掉才安全。
出图 128 并补一点边：第一人称手持会把物品图放大到上百像素，64 会被线性过滤抹平（用户 2026-10-11 反馈糊）。

用法：python tools/make_component_textures.py [底图.png]
输出：src/main/resources/assets/tacz_gun_level/textures/item/upgrade_component_<i|ii|iii|iv>.png
"""
import os

from PIL import Image, ImageDraw, ImageFilter

from make_core_textures import trim

SRC_DEFAULT = os.path.join("tools", "component_assets", "upgrade_components_sheet.png")
OUT_DIR = os.path.join("src", "main", "resources", "assets",
                       "tacz_gun_level", "textures", "item")
SIZE = 128
# 抠干净的图本体是贴边裁的，补 2% 边免得尖角顶在物品框上
MARGIN_RATIO = 0.02

# 泛洪填充用的标记色：底图里没有品红，拿来当「这是背景」的记号
MARK = (255, 0, 255)
THRESH = 60

# 四格在底图里的取值范围（x0, y0, x1, y1），按 1536x1024 的中线切。
# haze=False 的那格自己就是绿的，不能再按颜色丢绿，否则会把本体啃掉
QUADRANTS = {
    "i": ((0, 0, 0.5, 0.5), True),
    "ii": ((0.5, 0, 1.0, 0.5), False),
    "iii": ((0, 0.5, 0.5, 1.0), True),
    "iv": ((0.5, 0.5, 1.0, 1.0), True),
}


def unkey_floodfill(piece, drop_green_haze):
    """把和边框连成一片的绿幕填成 MARK，再按 MARK 反出 alpha（保留物体自身的绿色）。
    非绿色的物体还要把外围那圈绿辉光也丢掉，不然金/紫的尖角会带绿毛边。"""
    rgb = piece.convert("RGB")
    w, h = rgb.size
    for seed in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1),
                 (w // 2, 0), (w // 2, h - 1), (0, h // 2), (w - 1, h // 2)):
        ImageDraw.floodfill(rgb, seed, MARK, thresh=THRESH)
    px = rgb.load()
    alpha = bytearray(
        0 if px[x, y] == MARK
        or (drop_green_haze and is_screen_green(*px[x, y]))
        else 255
        for y in range(h) for x in range(w)
    )
    mask = Image.frombytes("L", rgb.size, bytes(alpha))
    out = rgb.convert("RGBA")
    out.putalpha(mask)
    return out


def drop_strays(img):
    """只留最大的一块。绿幕里没被边框泛洪够到的绿光斑（物体下方那团反光、边缘残留的
    黄绿辉光）会自成小块留在图里，既污染图标又把裁边范围拉偏、本体显得又小又歪。
    四张图的设计都是单个连通体，砍掉小碎片不会丢内容。"""
    alpha = img.split()[3]
    px = alpha.load()
    w, h = alpha.size
    seen = [bytearray(w) for _ in range(h)]
    best = None
    for sy in range(h):
        for sx in range(w):
            if seen[sy][sx] or px[sx, sy] < 128:
                continue
            stack = [(sx, sy)]
            seen[sy][sx] = 1
            blob = []
            while stack:
                cx, cy = stack.pop()
                blob.append((cx, cy))
                for ny in range(max(0, cy - 1), min(h, cy + 2)):
                    for nx in range(max(0, cx - 1), min(w, cx + 2)):
                        if not seen[ny][nx] and px[nx, ny] >= 128:
                            seen[ny][nx] = 1
                            stack.append((nx, ny))
            if best is None or len(blob) > len(best):
                best = blob
    keep = {tuple(p) for p in best}
    out = img.copy()
    op = out.load()
    for y in range(h):
        for x in range(w):
            if (x, y) not in keep:
                op[x, y] = (0, 0, 0, 0)
    return out


def is_screen_green(r, g, b):
    return g > 140 and g - max(r, b) > 55


def main():
    src = os.environ.get("COMPONENT_SHEET") or SRC_DEFAULT
    sheet = Image.open(src).convert("RGB")
    w, h = sheet.size
    os.makedirs(OUT_DIR, exist_ok=True)
    for name, (box, drop_haze) in QUADRANTS.items():
        ax, ay, bx, by = box
        piece = sheet.crop((int(ax * w), int(ay * h), int(bx * w), int(by * h)))
        keyed = trim(drop_strays(unkey_floodfill(piece, drop_haze)))
        margin = max(1, round(max(keyed.size) * MARGIN_RATIO))
        padded = Image.new("RGBA", (keyed.size[0] + margin * 2, keyed.size[1] + margin * 2),
                           (0, 0, 0, 0))
        padded.paste(keyed, (margin, margin), keyed)
        side = max(padded.size)
        canvas = Image.new("RGBA", (side, side), (0, 0, 0, 0))
        canvas.paste(padded, ((side - padded.size[0]) // 2, (side - padded.size[1]) // 2), padded)
        icon = canvas.resize((SIZE, SIZE), Image.LANCZOS)
        icon = icon.filter(ImageFilter.UnsharpMask(radius=max(1, SIZE // 64),
                                                   percent=110, threshold=2))
        path = os.path.join(OUT_DIR, "upgrade_component_%s.png" % name)
        icon.save(path)
        print("写出 %s（裁边后 %dx%d）" % (path, keyed.size[0], keyed.size[1]))


if __name__ == "__main__":
    main()
