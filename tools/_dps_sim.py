import random

# 原版护甲：DamageUtil.getDamageLeft(damage, armor, toughness)
#   f3 = 2 + toughness/4
#   f4 = clamp(armor - damage/f3, armor*0.2, 20)      # MathHelper.clamp(value, min, max)
#   返回 damage * (1 - f4/25)                          # 减伤上限 20/25 = 80%
TARGETS = {
    "无甲（假人/僵尸）": (0.0, 0.0),
    "铁甲（armor 15）": (15.0, 0.0),
    "钻甲（armor 20+t2）": (20.0, 2.0),
    "合金甲（armor 30+t20）": (30.0, 20.0),
}
RPM, MAG, DMG0, R0, RELOAD = 600, 30, 5.0, 0.25, 2.6
LV_DMG, LV_INTERVAL, LV_RELOAD = 1.4, 0.68, 0.80


def armor_left(dmg, armor, tough):
    f3 = 2.0 + tough / 4.0
    f4 = min(max(armor - dmg / f3, armor * 0.2), 20.0)
    return dmg * (1.0 - f4 / 25.0)


def dps(q, k, armor, seed=7, cycles=6000):
    """只带破甲强攻 vs 无芯片，LV5 AK-47 持续射击（含换弹）的 DPS 比"""
    rng = random.Random(seed)
    dt = (60.0 / RPM) * LV_INTERVAL
    lock = RELOAD * LV_RELOAD
    a_armor, a_tough = armor
    t = total = 0.0
    for _ in range(cycles):
        for _ in range(MAG):
            d = DMG0 * LV_DMG
            r = R0
            if rng.random() < q:
                d *= k
                r = 1.0
            landed = armor_left(d * (1 - r), a_armor, a_tough) + d * r
            total += landed
            t += dt
        t += lock
    return total / t


print("固定「无甲 +20%」这条约束下：k = 1 + 0.20/q，各护甲档的提升率")
print()
print("%-10s %-12s %s" % ("触发率", "增伤倍率 k", "  ".join("%-22s" % n for n in TARGETS)))
for lv in (0.02, 0.028, 0.04, 0.055, 0.08, 0.12, 0.20):
    q = lv * 5
    if q > 1:
        continue
    k = 1 + 0.20 / q
    row = []
    base_nochip = None
    for name, ar in TARGETS.items():
        base = dps(0.0, 1.0, ar)
        row.append((dps(q, k, ar) / base - 1) * 100)
    print("LV5 %.0f%%   x%.2f      %s" % (q * 100, k, "  ".join("%+21.1f%%" % v for v in row)))
