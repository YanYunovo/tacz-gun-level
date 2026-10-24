# -*- coding: utf-8 -*-
"""升级台/芯片装配台的 Z-fighting 定点修复 + 细节精致化（改 machine_assets 源件）。

两台模型 74 位以后的元素序号不同（芯片台那一段是插槽装饰不是灯条），
所以修复清单按模型分开写；公共部分（底座四角金柱、顶板埋面、笼柱与顶梁）序号一致。

- 金柱（#38~41）north/south 面与主体（#7）共面：柱体沿 z 向外推 0.06（肉眼不可见，共面消失）。
- 顶板（#47）down 面埋在大托盘（#44）内部：删除该面。
- 笼柱（#48/#49）顶到 y19 与顶梁（#50）三面共面：柱顶缩到 18.2 与梁底对面法线相接，删 up 面。
- 仅升级台：笼柱（#65/#66）同上（顶梁是 #67）；弹匣导轨（#63）与橡胶垫（#64）x 交叠 0.3
  收到 5.1；灯条（#76/78/80/82）顶端缩到 15.8 与灯帽底对面法线相接。
- 精致化：基座金环（#5）四角加 0.5³ 金螺柱（坐在环顶上）—— 四角铆钉的收尾感。
"""
import io
import json
import os

BASE = os.path.dirname(os.path.abspath(__file__))
MODELS = os.path.join(BASE, "machine_assets", "models")

STUDS = [(0.75, 0.75), (14.05, 0.75), (0.75, 14.05), (14.05, 14.05)]

COMMON = {
    "pillars": ((38, 0.94, 2.4), (40, 0.94, 2.4), (39, 13.6, 15.06), (41, 13.6, 15.06)),
    "del_face": ((47, "down"),),
    "shorten_posts": ((48, 18.2), (49, 18.2)),
}


def apply(path, lamp_strips=()):
    with io.open(path, encoding="utf-8") as f:
        m = json.load(f)
    el = m["elements"]

    def face_off(i, side):
        el[i]["faces"].pop(side, None)

    for i, z0, z1 in COMMON["pillars"]:
        el[i]["from"][2], el[i]["to"][2] = z0, z1
    for i, side in COMMON["del_face"]:
        face_off(i, side)
    for i, y in COMMON["shorten_posts"]:
        el[i]["to"][1] = y
        face_off(i, "up")
    for i, y in lamp_strips:
        el[i]["to"][1] = y
    for x0, z0 in STUDS:
        el.append({"from": [x0, 4.3, z0], "to": [x0 + 0.5, 4.75, z0 + 0.5],
                   "faces": {"north": {"texture": "#gold"},
                             "south": {"texture": "#gold"},
                             "east": {"texture": "#gold"},
                             "west": {"texture": "#gold"},
                             "up": {"texture": "#gold"}}})
    with io.open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(m, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print("patched", os.path.basename(path))


apply(os.path.join(MODELS, "chip_assembly_table.json"))
# 升级台独有：第二对笼柱、导轨、灯条
path_gun = os.path.join(MODELS, "gun_upgrade_table.json")
apply(path_gun, lamp_strips=((76, 15.8), (78, 15.8), (80, 15.8), (82, 15.8)))
with io.open(path_gun, encoding="utf-8") as f:
    model = json.load(f)
el = model["elements"]
el[65]["to"][1] = 18.2
el[65]["faces"].pop("up", None)
el[66]["to"][1] = 18.2
el[66]["faces"].pop("up", None)
el[63]["to"][0] = 5.1
with io.open(path_gun, "w", encoding="utf-8", newline="\n") as f:
    json.dump(model, f, ensure_ascii=False, indent=2)
    f.write("\n")
print("gun_upgrade extra fixes applied")
