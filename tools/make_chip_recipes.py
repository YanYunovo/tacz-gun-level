"""从 Chip / ChipTier 枚举生成芯片经济件配方，同时写进 Fabric 与 Forge 两个工程。

三件套一条链：随机X芯片（右键抽一颗 + 送一个破碎件）→ 拆芯片得破碎件 → 9 破碎件合成自选包。
每个品级一套，金蓝各自分池，所以新增一颗芯片或一档品级后重跑一次即可（迅雷之音那次就是忘了跑，
配方表里没有它）。

随机包的用料按品级分贵贱：金芯片要下界合金锭，蓝芯片只用青金石 + 铁锭。

用法：python tools/make_chip_recipes.py
"""
import io
import json
import os
import pathlib
import re

HERE = pathlib.Path(__file__).resolve().parent
ROOT = HERE.parent                      # tacz-gun-level
OTHER = ROOT.parent / "tacz-gun-level-forge"
NS = "tacz_gun_level"
JAVA = ROOT / "src/main/java/com/eternal/gunlevel/effect"

# 品级 -> (工作台排版, 字母对应的材料)。中心最贵，四角次之，十字最便宜。
# 档次是用户定的：蓝 < 紫 < 金，所以中心依次是 铁锭 / 钻石 / 下界合金锭。
RANDOM_SHAPE = {
    "GOLD": (["GRG", "RNR", "GRG"],
             {"G": "minecraft:gold_ingot", "R": "minecraft:redstone",
              "N": "minecraft:netherite_ingot"}),
    "BLUE": (["LRL", "RIR", "LRL"],
             {"L": "minecraft:lapis_lazuli", "R": "minecraft:redstone",
              "I": "minecraft:iron_ingot"}),
    "PURPLE": (["ARA", "RDR", "ARA"],
               {"A": "minecraft:amethyst_shard", "R": "minecraft:redstone",
                "D": "minecraft:diamond"}),
}


def enum_body(name, head, stop):
    src = io.open(JAVA / (name + ".java"), encoding="utf-8").read()
    body = src[src.index(head):]
    return body[:body.index(stop)]


def chips():
    """[(芯片物品 id, 品级)]，直接从 Chip 枚举读，与 Chip#itemId 一致"""
    body = enum_body("Chip", "public enum Chip", "public String displayName")
    return [(tier.lower() + "_tactical_chip_" + n.lower(), tier)
            for n, tier in re.findall(r"^\t([A-Z][A-Z0-9_]+)\(ChipTier\.(\w+)\)[,;]$", body, re.M)]


def tiers():
    body = enum_body("ChipTier", "public enum ChipTier", "public String id")
    return re.findall(r"^\t([A-Z][A-Z0-9_]+)[,;]$", body, re.M)


def broken(tier):
    return "%s:broken_%s_chip" % (NS, tier.lower())


def dump(path, obj):
    io.open(path, "w", encoding="utf-8", newline="\n").write(
        json.dumps(obj, indent=2, ensure_ascii=False) + "\n")


def recipes():
    out = {}
    for tier in tiers():
        low = tier.lower()
        pattern, key = RANDOM_SHAPE[tier]
        out["random_%s_chip" % low] = {
            "type": "minecraft:crafting_shaped",
            "pattern": pattern,
            "key": {k: {"item": v} for k, v in key.items()},
            "result": {"item": "%s:random_%s_chip" % (NS, low), "count": 1},
        }
        # 9 破碎 → 自选包：同输入多输出的配方在工作台上挑不了，所以「选哪颗」交给界面
        out["%s_chip_pack" % low] = {
            "type": "minecraft:crafting_shapeless",
            "ingredients": [{"item": broken(tier)}] * 9,
            "result": {"item": "%s:%s_chip_pack" % (NS, low), "count": 1},
        }
    for chip, tier in chips():
        out["%s_into_broken" % chip] = {
            "type": "minecraft:crafting_shapeless",
            "ingredients": [{"item": "%s:%s" % (NS, chip)}],
            "result": {"item": broken(tier), "count": 4},
        }
    return out


def main():
    missing = {t for _, t in chips()} - set(tiers())
    if missing:
        raise SystemExit("Chip 里出现了未知品级 %s，先在 ChipTier 和 RANDOM_SHAPE 里补上" % sorted(missing))
    for base in (ROOT, OTHER):
        target = base / ("src/main/resources/data/%s/recipes" % NS)
        os.makedirs(target, exist_ok=True)
        for name, obj in recipes().items():
            dump(target / (name + ".json"), obj)
        print("wrote", len(os.listdir(target)), "recipes into", target)


if __name__ == "__main__":
    main()
