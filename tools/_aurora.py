"""极光追击：攒够 HIT_NEED 次命中 → 特殊换弹 → 这一匣容量翻倍且射速 +R×等级，匣内不再攒命中。
不计换弹时间，所以提升全部来自「射速变快」和「加速窗口变长（翻倍带来的）」。

一个周期：先打 HIT_NEED/hit_rate 发普通弹攒够命中，再打 2N 发加速弹。
  普通间隔 t，加速间隔 t/(1+R) →
  提升率 = (普通发数 + 2N) / (普通发数 + 2N/(1+R)) - 1

用法：python tools/_aurora.py <tacz jar> [每级射速加成] [命中数阈值] [命中率]
"""
import json
import re
import sys
import zipfile

JAR = sys.argv[1]
PREFIX = "assets/tacz/custom/tacz_default_gun/tacz/guns/data/"
RATE = float(sys.argv[2]) if len(sys.argv) > 2 else 0.08
HIT_NEED = int(sys.argv[3]) if len(sys.argv) > 3 else 20
HIT_RATE = float(sys.argv[4]) if len(sys.argv) > 4 else 1.0
LEVEL = 5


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
            ext = j.get("extended_mag_ammo_amount") or []
            guns[gid] = {
                "mag": int(j.get("ammo_amount", 0) or 0),
                "ext": max([int(v) for v in ext if str(v).isdigit()] or [0]) if ext else 0,
                "rpm": float(j.get("rpm", 0) or 0),
            }
    return guns


def uplift(n, rate, charge_shots, doubled=True):
    """一个周期里：charge_shots 发普通 + （翻倍就 2n，否则 n）发加速"""
    boost = 2 * n if doubled else n
    return (charge_shots + boost) / (charge_shots + boost / (1 + rate)) - 1


def main():
    guns = load()
    rate = RATE * LEVEL
    charge = HIT_NEED / HIT_RATE
    print("=== LV%d  射速 +%.1f%%/级(共 +%.1f%%)  攒 %s 发命中(命中率 %.0f%%) ===（不计换弹时间）"
          % (LEVEL, RATE * 100, rate * 100, "%.0f" % charge, HIT_RATE * 100))
    print("%-15s %5s %5s %9s %9s %9s" % ("枪", "弹匣", "扩容", "DPS提升", "只加速", "加速占比"))
    for gid, g in sorted(guns.items(), key=lambda kv: -kv[1]["mag"]):
        n = g["mag"]
        print("%-15s %5d %5d %8.1f%% %8.1f%% %8.0f%%"
              % (gid, n, max(n, g["ext"]), 100 * uplift(n, rate, charge),
                 100 * uplift(n, rate, charge, False), 100 * 2 * n / (charge + 2 * n)))
    print()
    print("拆解：「只加速」= 同样攒 %s 发但加速匣只有 N 发（不翻倍）。" % ("%.0f" % charge))
    print("      翻倍不加一点伤害，它的作用是把加速窗口从 N 发拉成 2N 发，摊薄前面攒命中的那段普通弹；")
    print("      「加速占比」就是加速窗口占整个周期的发数比例 —— 逐枪差异全在这一列，弹匣越大越划算。")


if __name__ == "__main__":
    main()
