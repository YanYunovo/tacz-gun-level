# -*- coding: utf-8 -*-
"""模型 Z-fighting 自检：枚举所有「同朝向且共面」的面片对（含完全重叠或部分重叠），
以及侧距 < 0.15 的贴面缝隙（近距离闪烁源）。只报相同法线方向 —— 对面法线（上下相接）
是安全的堆叠，不报。

用法：python tools/check_model_zfight.py [模型名 ...]（默认检查 machine_assets/models 全部）
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
MODEL_DIR = os.path.join(HERE, "machine_assets", "models")

AXES = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1),
        "north": (2, 0), "south": (2, 1)}


def overlaps_1d(a0, a1, b0, b1):
    return min(a1, b1) - max(a0, b0) > 1e-9


def check(name, path):
    with open(path, encoding="utf-8") as f:
        model = json.load(f)
    elements = model["elements"]
    faces = []  # (axis, sign, plane, lo1, lo2, hi1, hi2, tex, idx)
    for idx, el in enumerate(elements):
        f_, t_ = el["from"], el["to"]
        for side, (axis, sign) in AXES.items():
            if side not in el["faces"]:
                continue
            plane = t_[axis] if sign else f_[axis]
            others = [i for i in range(3) if i != axis]
            faces.append((axis, sign, plane,
                          f_[others[0]], f_[others[1]], t_[others[0]], t_[others[1]],
                          el["faces"][side]["texture"], idx))
    problems = []
    warns = []
    for i in range(len(faces)):
        for j in range(i + 1, len(faces)):
            a, b = faces[i], faces[j]
            if a[0] != b[0] or a[1] != b[1] or abs(a[2] - b[2]) > 1e-9:
                continue
            if overlaps_1d(a[3], a[5], b[3], b[5]) and overlaps_1d(a[4], a[6], b[4], b[6]):
                problems.append("Z-FIGHT %s#%d 与 %s#%d 在 %s 面 %s 平面上重叠"
                                 % (name, a[8], name, b[8],
                                    {v: k for k, v in AXES.items()}[(a[0], a[1])], a[2]))
    # 近距贴面（同法线、平面差 0 < d < 0.15 且投影重叠）：多数是「前凸件遮挡后方面」
    # 的安全关系（深度测试分得开），只有共面才会真闪 —— 这里降级为提示，仅人工参考。
    for i in range(len(faces)):
        for j in range(len(faces)):
            if i == j:
                continue
            a, b = faces[i], faces[j]
            if a[0] != b[0] or a[1] != b[1]:
                continue
            d = b[2] - a[2]
            if 1e-9 < d < 0.15 and overlaps_1d(a[3], a[5], b[3], b[5]) \
                    and overlaps_1d(a[4], a[6], b[4], b[6]):
                warns.append("%s#%d 与 %s#%d（%s 面，间距 %.2f）"
                             % (name, a[8], name, b[8],
                                {v: k for k, v in AXES.items()}[(a[0], a[1])], d))
    return problems, warns


def main():
    names = sys.argv[1:]
    if not names:
        names = [f[:-5] for f in os.listdir(MODEL_DIR) if f.endswith(".json")]
    total = 0
    for name in names:
        problems, warns = check(name, os.path.join(MODEL_DIR, name + ".json"))
        print("%s: %s（近距贴面提示 %d 条）"
              % (name, "OK" if not problems else "%d 个 Z-FIGHT" % len(problems), len(warns)))
        for p in problems:
            print("   ", p)
        total += len(problems)
    sys.exit(1 if total else 0)


if __name__ == "__main__":
    main()
