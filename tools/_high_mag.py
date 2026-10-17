"""高能弹匣：基础伤害=点数（和面板伤害同区，会再吃等级加成），伤害加成=百分比乘区。
窗口 = 开这一发时弹匣余量 > threshold；DPS 提升 = 覆盖率 ×（窗口内倍率-1）。
"""
import json
import re
import sys
import zipfile

JAR = sys.argv[1]
PREFIX = "assets/tacz/custom/tacz_default_gun/tacz/guns/data/"
THRESH = int(sys.argv[2]) if len(sys.argv) > 2 else 20
FLAT = float(sys.argv[3]) if len(sys.argv) > 3 else 0.25   # 每级加多少点基础伤害
BONUS = float(sys.argv[4]) if len(sys.argv) > 4 else 0.025  # 每级伤害加成


def load():
    guns = {}
    with zipfile.ZipFile(JAR) as z:
        for n in [x for x in z.namelist() if x.startswith(PREFIX) and x.endswith("_data.json")]:
            txt = re.sub(r",(\s*[}\]])", r"\1", re.sub(r"//[^\n]*", "", z.read(n).decode("utf-8", "replace")))
            gid = n[len(PREFIX):-len("_data.json")]
            try:
                j = json.loads(txt)
            except Exception:
                continue
            b = j.get("bullet", {})
            adj = (b.get("extra_damage") or {}).get("damage_adjust") or []
            ds = [float(x.get("damage", 0) or 0) for x in adj]
            guns[gid] = {
                "mag": int(j.get("ammo_amount", 0) or 0),
                "ext": j.get("extended_mag_ammo_amount") or [],
                "dmg": float(b.get("damage", 0) or 0),
                "close": ds[0] if ds else 0.0,
                "far": ds[-1] if ds else 0.0,
            }
    return guns


def window(d, level):
    return (d + FLAT * level) / d * (1 + BONUS * level)


def main():
    guns = load()
    for lv in (5, 3):
        print("=== LV%d  阈值>%d  基础 +%.2f点/级(共 +%.2f)  加成 +%.1f%%/级(共 +%.1f%%) ==="
              % (lv, THRESH, FLAT, FLAT * lv, BONUS * 100, BONUS * lv * 100))
        rows = []
        for gid, g in sorted(guns.items(), key=lambda kv: -kv[1]["mag"]):
            u = 0.0 if g["mag"] <= THRESH else (g["mag"] - THRESH) / g["mag"]
            d = g["dmg"]
            win = window(d, lv)
            rows.append("%-15s 弹匣%-4s 伤害 面板%-5s 抵近%-5s 最远%-5s 覆盖%3.0f%%  窗口内 %+6.1f%%  DPS %+6.1f%%"
                        % (gid, g["mag"], "%.1f" % d, "%.1f" % (g["close"] or d), "%.1f" % (g["far"] or d),
                           100 * u, 100 * (win - 1), 100 * u * (win - 1)))
        print("\n".join(rows))
        print()
    print("参照：窗口内步枪吃等级加成后的实际倍率 = 点数加算 × 等级1.40 × 加成，等级段对所有枪一致，")
    print("     所以逐枪差异只来自「面板伤害是多少」和「弹匣多大」。m249 面板 4.0 → 点数最划算。")


if __name__ == "__main__":
    main()
