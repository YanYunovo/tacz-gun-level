"""破甲强攻收益 vs 武器自带 armor_ignore。用真实 TACZ 枪数据。"""
import json
import re
import sys
import zipfile
from collections import defaultdict

JAR = sys.argv[1]
PREFIX = "assets/tacz/custom/tacz_default_gun/tacz/guns/data/"


def load_guns():
    """枪的数据 JSON 是平铺的：顶层直接 bullet.extra_damage.armor_ignore"""
    guns = {}
    with zipfile.ZipFile(JAR) as z:
        names = [n for n in z.namelist() if n.startswith(PREFIX) and n.endswith("_data.json")]
        for n in names:
            txt = z.read(n).decode("utf-8", "replace")
            txt = re.sub(r"//[^\n]*", "", txt)
            txt = re.sub(r",(\s*[}\]])", r"\1", txt)
            gid = n[len(PREFIX):-len("_data.json")]
            try:
                j = json.loads(txt)
            except Exception:
                print("skip %s" % gid)
                continue
            bullet = j.get("bullet", {})
            extra = bullet.get("extra_damage", {}) or {}
            cd = (j.get("reload", {}) or {}).get("cooldown", {}) or {}
            guns[gid] = {
                "r0": float(extra.get("armor_ignore", 0.0) or 0.0),
                "damage": float(bullet.get("damage", 0.0) or 0.0),
                "rpm": float(j.get("rpm", 0) or 0),
                "ammo": int(j.get("ammo_amount", 0) or 0),
                "cooldown": float(cd.get("empty", 0) or 0),
            }
    return guns


def rho(armor, toughness, dmg):
    """原版 DamageUtil.getDamageLeft：返回护甲后的伤害占比"""
    f3 = 2.0 + toughness / 4.0
    f4 = max(min(armor - dmg / f3, 20.0), armor * 0.2)
    return 1.0 - f4 / 25.0


TARGETS = {
    "无甲": (0, 0),
    "皮甲": (7, 0),
    "铁甲": (15, 0),
    "钻甲": (20, 8),
    "合金甲": (20, 20),
}

# 芯片参数：argv[2]=触发率 argv[3]=触发倍率（默认按建议值）
Q = float(sys.argv[2]) if len(sys.argv) > 2 else 0.20
K = float(sys.argv[3]) if len(sys.argv) > 3 else 2.00


def b_of(r0, rr):
    return r0 + (1.0 - r0) * rr


MODELS = {
    "顶满 r'=1": lambda r0: 1.0,
    "抬到下限 max(r0,0.5)": lambda r0: max(r0, 0.5),
    "加值 r0+0.40": lambda r0: min(1.0, r0 + 0.40),
    "加值 r0+0.25": lambda r0: min(1.0, r0 + 0.25),
    "补一半缺口 0.5+0.5r0": lambda r0: 0.5 + 0.5 * r0,
    "补四分之一 0.25+0.75r0": lambda r0: 0.25 + 0.75 * r0,
}


def main():
    guns = load_guns()
    print("guns=%d  r0 分布=%s" % (len(guns), sorted({round(i["r0"], 3) for i in guns.values()})))
    bands = defaultdict(list)
    rows = []
    for name, model in MODELS.items():
        line = [name]
        gains = defaultdict(list)
        for gid, info in guns.items():
            r0 = info["r0"]
            d = info["damage"] or 4.0
            for tname, (a, t) in TARGETS.items():
                rr = rho(a, t, d)
                base = b_of(r0, rr)
                rp = model(r0)
                proc = rp + (1.0 - rp) * rr
                gain = ((1.0 - Q) * base + Q * K * proc) / base - 1.0
                gains[tname].append((gid, r0, gain))
        for tname in TARGETS:
            vals = [g for _, _, g in gains[tname]]
            line.append("%s 均+%.0f%% [+%.0f%%~+%.0f%%]" % (tname, 100 * sum(vals) / len(vals),
                                                            100 * min(vals), 100 * max(vals)))
        rows.append(line)

    w = max(len(l[0]) for l in rows) + 2
    for line in rows:
        print(line[0].ljust(w) + " | ".join(line[1:]))

    print("\n=== 钻甲目标：按武器自带穿甲逐枪（LV5, q=20%%, k=2.0）===")
    order = sorted(guns.items(), key=lambda kv: (kv[1]["r0"], kv[1]["damage"]))
    hdr = "gun".ljust(13) + "r0   dmg    " + "".join(("M%d" % (k + 1)).ljust(9) for k in range(len(MODELS)))
    print(hdr)
    for gid, info in order:
        r0 = info["r0"]
        d = info["damage"] or 4.0
        rr = rho(20, 8, d)
        base = b_of(r0, rr)
        cells = []
        for model in MODELS.values():
            rp = model(r0)
            proc = rp + (1.0 - rp) * rr
            cells.append(("+%.0f%%" % (100 * (((1 - Q) * base + Q * K * proc) / base - 1))).ljust(9))
        print(gid.ljust(13) + ("%.2f" % r0).ljust(5) + ("%.1f" % d).ljust(7) + "".join(cells))

    print("\n=== 无甲目标（应恒为 +20%，与武器无关）===")
    print("检查：%.1f%%" % (100 * Q * (K - 1)))


if __name__ == "__main__":
    main()
