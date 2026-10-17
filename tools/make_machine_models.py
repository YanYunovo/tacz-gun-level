"""把 tools/machine_assets 里的机器模型装进模组资源，每台一个 1x1 方块。

每台机器一条配置：方块名（= 注册名 = models/<name>.json）、源素材命名空间、贴图子目录、
进包后的贴图前缀、模型正面朝哪个方向。脚本做四件事：
  models/block/<name>.json   换命名空间 + 前缀、particle 统一指橡木木板、丢掉源文件的 display/credit、落地底座撑满整格
  blockstates/<name>.json    4 个 facing 变体，用 y 旋转把模型的正面转到玩家那侧
  models/item/<name>.json    parent 指向上面那个块模型
  textures/block/*.png       按前缀改名拷贝，避免不同机器的同名贴图互相覆盖

朝向：blockstate 的 y 是俯视顺时针，模型正面在 north 时 facing=east 就填 90；
正面在别的方向时整张表跟着平移（见 facing_table）。

用法：python tools/make_machine_models.py
"""
import json
import os
import shutil

SRC = os.path.join("tools", "machine_assets")
SRC_MODEL = os.path.join(SRC, "models")
SRC_TEX = os.path.join(SRC, "textures")
ASSETS = os.path.join("src", "main", "resources", "assets", "tacz_gun_level")
OUT_MODEL = os.path.join(ASSETS, "models", "block")
OUT_ITEM = os.path.join(ASSETS, "models", "item")
OUT_STATE = os.path.join(ASSETS, "blockstates")
OUT_TEX = os.path.join(ASSETS, "textures", "block")

NS = "tacz_gun_level"

# 三台的破坏粒子统一套橡木木板（方块本身是金属外壳，用自家的深色金属贴图打出来的
# 碎屑像墨块；粒子取块模型的 particle 精灵，这里直接指向原版贴图）
PARTICLE = "minecraft:block/oak_planks"

ORDER = ("north", "east", "south", "west")

# front 是模型画好的那一面朝向：升级台正面朝 north，元素合成台的拱架在 north 所以正面是 south
MACHINES = (
    {"name": "gun_upgrade_table", "src_ns": "eternal_gunsmith", "tex_dir": "common",
     "prefix": "", "front": "north", "wired": True},
    {"name": "chip_assembly_table", "src_ns": "eternal_gunsmith", "tex_dir": "common",
     "prefix": "", "front": "north", "wired": True},
    {"name": "element_synthesis_table", "src_ns": "element_alchemy", "tex_dir": "element_synthesis",
     "prefix": "alchemy_", "front": "south", "wired": True},
)

# 上一版「单格占位 + 模型跨两格」的产物，回到 1x1 后要清掉
STALE = ("_base", "_alt")


def retexture(textures, src_ns, prefix):
    out = {}
    for key, ref in textures.items():
        ns, tail = ref.split(":", 1)
        if ns != src_ns:
            raise SystemExit(f"贴图 {ref} 不在期望的 {src_ns}: 命名空间下")
        path, name = tail.split("/", 1)
        out[key] = f"{NS}:{path}/{prefix}{name}"
    if "particle" not in out:
        out["particle"] = out.get("metal_dark", next(iter(out.values())))
    # 不管源文件写的是什么，破坏粒子一律换成橡木木板
    out["particle"] = PARTICLE
    return out


def facing_table(front):
    start = ORDER.index(front)
    return {ORDER[(start + i) % 4]: (90 * i) % 360 for i in range(4)}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(data, handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    print("写出", path)


def remove_stale(name):
    for suffix in STALE:
        for folder in (OUT_MODEL, OUT_ITEM):
            path = os.path.join(folder, name + suffix + ".json")
            if os.path.exists(path):
                os.remove(path)
                print("删除", path)


def seal_base(model):
    """源素材的机器普遍内缩一圈（底座只到 x/z 1~15），方块格边缘留一条缝，
    低角度能直接看穿整个方块。把落地元素里 footprint 最大的当底座撑满整格，
    贴边的面补 cullface，其余落地元素的底面和它共面、删掉免得从下面看 z-fighting。"""
    grounded = [e for e in model["elements"] if e["from"][1] == 0]
    if not grounded:
        return "没有落地元素，未封底"
    base = max(grounded,
               key=lambda e: (e["to"][0] - e["from"][0]) * (e["to"][2] - e["from"][2]))
    before = [base["from"][0], base["from"][2], base["to"][0], base["to"][2]]
    base["from"][0] = base["from"][2] = 0.0
    base["to"][0] = base["to"][2] = 16.0
    cull = {"west": base["from"][0] == 0, "east": base["to"][0] == 16,
            "north": base["from"][2] == 0, "south": base["to"][2] == 16,
            "down": base["from"][1] == 0}
    for side, flush in cull.items():
        if flush and side in base["faces"]:
            base["faces"][side]["cullface"] = side
    hidden = 0
    for e in grounded:
        if e is not base and "down" in e["faces"]:
            del e["faces"]["down"]
            hidden += 1
    return "底座 %s -> 0~16，补 cullface，删掉 %d 个共面底面" % (before, hidden)


def model_of(machine):
    path = os.path.join(SRC_MODEL, machine["name"] + ".json")
    with open(path, encoding="utf-8") as handle:
        src = json.load(handle)
    model = {
        "parent": "minecraft:block/block",
        "textures": retexture(src["textures"], machine["src_ns"], machine["prefix"]),
        "elements": src["elements"],
    }
    return model, seal_base(model)


def blockstate_of(machine):
    variants = {}
    for facing, y in facing_table(machine["front"]).items():
        model = f"{NS}:block/{machine['name']}"
        variants[f"facing={facing}"] = {"model": model} if y == 0 else {"model": model, "y": y}
    return {"variants": variants}


def copy_textures():
    copied = set()
    for machine in MACHINES:
        folder = os.path.join(SRC_TEX, machine["tex_dir"])
        for png in sorted(os.listdir(folder)):
            dest = os.path.join(OUT_TEX, machine["prefix"] + png)
            if dest in copied:
                continue
            shutil.copyfile(os.path.join(folder, png), dest)
            copied.add(dest)
    print("拷贝贴图", len(copied), "张 ->", OUT_TEX)


def main():
    for folder in (OUT_MODEL, OUT_ITEM, OUT_STATE, OUT_TEX):
        os.makedirs(folder, exist_ok=True)
    copy_textures()

    for machine in MACHINES:
        name = machine["name"]
        remove_stale(name)
        model, note = model_of(machine)
        print(name, "封底：", note)
        write(os.path.join(OUT_MODEL, name + ".json"), model)
        if machine["wired"]:
            write(os.path.join(OUT_STATE, name + ".json"), blockstate_of(machine))
            write(os.path.join(OUT_ITEM, name + ".json"), {"parent": f"{NS}:block/{name}"})

    for machine in MACHINES:
        with open(os.path.join(OUT_MODEL, machine["name"] + ".json"), encoding="utf-8") as handle:
            model = json.load(handle)
        xs = [c for e in model["elements"] for c in (e["from"][0], e["to"][0])]
        zs = [c for e in model["elements"] for c in (e["from"][2], e["to"][2])]
        print(f"{machine['name']}: 元素 {len(model['elements'])} 个，"
              f"x {min(xs)}~{max(xs)}，z {min(zs)}~{max(zs)}，正面 {machine['front']}")


if __name__ == "__main__":
    main()
