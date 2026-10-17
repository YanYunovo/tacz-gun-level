"""从 Chip 枚举生成金芯片相关配方，同时写进 Fabric 与 Forge 两个工程。

新增一颗金芯片后重跑一次即可：随机金芯片的奖池、9 破碎自选合成、1 芯片拆 4 破碎都会跟着多一条。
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
BROKEN = f"{NS}:broken_gold_chip"


def chip_ids():
    """枚举常量名 -> 注册名（与 Chip#itemId 一致）"""
    src = io.open(ROOT / "src/main/java/com/eternal/gunlevel/effect/Chip.java", encoding="utf-8").read()
    body = src[src.index("public enum Chip"):]
    body = body[:body.index("public String displayName")]
    names = re.findall(r"^\t([A-Z][A-Z0-9_]+)[,;]$", body, re.M)
    return ["tactical_chip_" + n.lower() for n in names]


def dump(path, obj):
    io.open(path, "w", encoding="utf-8", newline="\n").write(
        json.dumps(obj, indent=2, ensure_ascii=False) + "\n")


def recipes():
    out = {}
    out["random_gold_chip"] = {
        "type": "minecraft:crafting_shaped",
        "pattern": ["GRG", "RNR", "GRG"],
        "key": {
            "G": {"item": "minecraft:gold_ingot"},
            "R": {"item": "minecraft:redstone"},
            "N": {"item": "minecraft:netherite_ingot"},
        },
        "result": {"item": f"{NS}:random_gold_chip", "count": 1},
    }
    # 9 破碎 → 自选包：同输入多输出的配方在工作台上挑不了，所以「选哪颗」交给界面
    out["gold_chip_pack"] = {
        "type": "minecraft:crafting_shapeless",
        "ingredients": [{"item": BROKEN}] * 9,
        "result": {"item": f"{NS}:gold_chip_pack", "count": 1},
    }
    for chip in chip_ids():
        out[f"{chip}_into_broken"] = {
            "type": "minecraft:crafting_shapeless",
            "ingredients": [{"item": f"{NS}:{chip}"}],
            "result": {"item": BROKEN, "count": 4},
        }
    return out


def main():
    for base in (ROOT, OTHER):
        target = base / f"src/main/resources/data/{NS}/recipes"
        os.makedirs(target, exist_ok=True)
        for name, obj in recipes().items():
            dump(target / f"{name}.json", obj)
        print("wrote", len(os.listdir(target)), "recipes into", target)


if __name__ == "__main__":
    main()
