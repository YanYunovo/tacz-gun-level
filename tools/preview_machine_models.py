"""把 models/block/<name>.json 的 cuboid 渲成等力图：没有游戏时目视几何、朝向和贴图。

逐像素正交光线投射（slab 求交 + 命中面反查 MC 的 uv 规则后按真实贴图取色），
所以出来的图和游戏里一样能看到「屏幕面板朝哪」「底座有没有封住」，不是色块示意。
各面亮度照抄原版：up 1.0 / down 0.5 / north,south 0.8 / east,west 0.6。

用法：python tools/preview_machine_models.py [模型名 ...]
输出：tools/machine_assets/_preview_<name>.png
"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

ASSETS = os.path.join("src", "main", "resources", "assets", "tacz_gun_level")
OUT_DIR = os.path.join("tools", "machine_assets")
SIDE_LIGHT = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "west": 0.6, "east": 0.6}
# (命中轴, 外法线方向) -> 面名
FACE_OF = {(0, -1): "west", (0, 1): "east", (1, -1): "down", (1, 1): "up",
           (2, -1): "north", (2, 1): "south"}
# 面名 -> (u 轴, u 是否反向, v 轴, v 是否反向)，MC/Blockbench 的 uv 自然参数化
FACE_AXES = {"down": (0, False, 2, False), "up": (0, False, 2, True),
             "north": (0, True, 1, True), "south": (0, False, 1, True),
             "west": (2, False, 1, True), "east": (2, True, 1, True)}
# 相机位置 = 模型中心 + 这个偏移（模型坐标：x 东、y 上、z 南），正交投影看向中心
VIEWS = (("front-left", (-1.15, 0.95, -1.35)), ("front-right", (1.15, 0.95, -1.35)),
         ("back", (0.0, 0.95, 1.5)), ("top", (0.0, 1.9, -0.25)))
RES = 260
SPAN = 26.0
BG = np.array([52, 52, 56], np.float32) / 255.0


def load_textures(model):
	out = {}
	for key, ref in model["textures"].items():
		if key == "particle":
			continue
		path = os.path.join(ASSETS, "textures", ref.split(":", 1)[1] + ".png")
		arr = np.array(Image.open(path).convert("RGBA"), np.float32) / 255.0
		out[key] = arr
	return out


def cast(boxes, textures, cam):
	center = np.array([8.0, 9.0, 8.0])
	pos = center + np.array(cam, np.float32) * 8.0
	d = center - pos
	d /= np.linalg.norm(d)
	world_up = np.array([0.0, 1.0, 0.0], np.float32) if abs(d[1]) < 0.95 \
		else np.array([0.0, 0.0, -1.0], np.float32)
	right = np.cross(d, world_up)
	right /= np.linalg.norm(right)
	up = np.cross(right, d)
	g = (np.arange(RES) + 0.5) / RES - 0.5
	px, py = np.meshgrid(g * SPAN, -g * SPAN)
	origin = (center[None, None, :] + px[..., None] * right + py[..., None] * up
	          - d * 40.0)
	best_t = np.full(px.shape, np.inf, np.float32)
	best = np.zeros(px.shape + (5,), np.float32)  # r,g,b, face index
	for (lo, hi, uvs) in boxes:
		t1 = (lo - origin) / d
		t2 = (hi - origin) / d
		# slab：每个轴上「进盒体」取小的、「出盒体」取大的，再跨轴取最晚的进 / 最早的出
		tin = np.minimum(t1, t2)
		tout = np.maximum(t1, t2)
		tmin = tin.max(axis=-1)
		tmax = tout.min(axis=-1)
		hit = (tmax >= np.maximum(tmin, 0.0)) & (tmax > 0) & (tmin < best_t)
		if not hit.any():
			continue
		t = np.where(hit, np.maximum(tmin, 0.0), np.inf)
		enter = np.argmax(np.where(hit[..., None], tin, -np.inf), axis=-1)
		side = np.where(d[enter] > 0, -1, 1)
		p = origin + t[..., None] * d
		rel = (p - lo) / (hi - lo)
		for axis in range(3):
			for sgn in (-1, 1):
				face = FACE_OF.get((axis, sgn))
				# 只处理这一批里确实被这一面命中的像素
				mask = hit & (enter == axis) & (side == sgn)
				if not mask.any() or face not in uvs:
					continue
				ua, urev, va, vrev = FACE_AXES[face]
				tex_key, (u0, v0, u1, v1) = uvs[face]
				ru = 1.0 - rel[..., ua] if urev else rel[..., ua]
				rv = 1.0 - rel[..., va] if vrev else rel[..., va]
				tex = textures[tex_key]
				tex_w, tex_h = tex.shape[1], tex.shape[0]
				ix = np.clip(((u0 + (u1 - u0) * ru) * tex_w / 16.0).round(), 0, tex_w - 1).astype(np.int32)
				iy = np.clip(((v0 + (v1 - v0) * rv) * tex_h / 16.0).round(), 0, tex_h - 1).astype(np.int32)
				tex_px = tex[iy[mask], ix[mask]]
				col = tex_px[:, :3] * tex_px[:, 3:4]
				col = col * SIDE_LIGHT[face]
				out = best[mask]
				out[:, :3] = col
				best[mask] = out
				new_t = best_t[mask]
				new_t[:] = t[mask]
				best_t[mask] = new_t
	img = np.where(np.isinf(best_t)[..., None], BG, best[..., :3])
	return (np.clip(img, 0, 1) * 255).astype(np.uint8)


def main(names):
	for name in names:
		with open(os.path.join(ASSETS, "models", "block", name + ".json"), encoding="utf-8") as f:
			model = json.load(f)
		textures = load_textures(model)
		boxes = []
		for e in model["elements"]:
			faces = {k: (v["texture"].lstrip("#"), v.get("uv"))
			         for k, v in e["faces"].items() if v["texture"].lstrip("#") in textures}
			if not faces:
				continue
			uvs = {}
			for face, (tex_key, uv) in faces.items():
				ua, _, va, _ = FACE_AXES[face]
				span_u, span_v = e["to"][ua] - e["from"][ua], e["to"][va] - e["from"][va]
				uvs[face] = (tex_key, uv if uv else [0, 0, span_u, span_v])
			boxes.append((np.array(e["from"], np.float32), np.array(e["to"], np.float32), uvs))
		sheet = Image.new("RGB", (RES * len(VIEWS), RES + 16), (30, 30, 34))
		label = ImageDraw.Draw(sheet)
		for i, (text, cam) in enumerate(VIEWS):
			sheet.paste(Image.fromarray(cast(boxes, textures, cam)), (i * RES, 16))
			label.text((i * RES + 6, 3), text, fill=(210, 210, 210))
		out = os.path.join(OUT_DIR, "_preview_%s.png" % name)
		sheet.save(out)
		print("wrote", out, "elements", len(boxes))


if __name__ == "__main__":
	main(sys.argv[1:] or ("gun_upgrade_table", "chip_assembly_table", "element_synthesis_table"))
