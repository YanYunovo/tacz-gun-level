"""芯片 tooltip 自检：占位符与实参对齐、中英键集一致、渲染后行宽不超 255px。

1.20.1 的 tooltip 完全不换行（TooltipComponent 只有 getWidth），一行超宽就被屏幕右边裁掉，
所以每加一行说明都该跑一次：

    python tools/check_chip_lang.py

宽度是估算：CJK 与全角标点按 9px、其余按 6px（比原版字体偏保守），
占位符按 LevelConfig 的默认值代入 —— 改数值后行宽会跟着变，所以这个脚本读的是配置本身。
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, "src", "main", "java", "com", "eternal", "gunlevel")
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "tacz_gun_level", "lang")
MAX_WIDTH = 255


def config_defaults():
    text = open(os.path.join(JAVA, "LevelConfig.java"), encoding="utf-8").read()
    out = {}
    for m in re.finditer(r"public\s+(?:double|int|float|boolean)\s+(\w+)\s*=\s*([^;]+);", text):
        try:
            out[m.group(1)] = float(m.group(2).strip().rstrip("df"))
        except ValueError:
            pass
    return out


CFG = config_defaults()


def num(v):
    return str(int(v)) if v == int(v) else "%.1f" % v


def decimal(v):
    if v == int(v):
        return str(int(v))
    text = "%.2f" % v
    return text[:-1] if text.endswith("0") else text


def render(kind, v):
    if kind == "percent":
        return num(v * 100) + "%"
    if kind == "decimal":
        return decimal(v)
    if kind == "string":
        return str(int(v))
    return num(v)


def split_args(blob):
    out, depth, cur = [], 0, ""
    for ch in blob:
        depth += ch in "(["
        depth -= ch in ")]"
        if ch == "," and depth == 0:
            out.append(cur.strip())
            cur = ""
        else:
            cur += ch
    if cur.strip():
        out.append(cur.strip())
    return out


def tooltip_calls():
    """TacticalChipItem 里每个 translatable 的 key 与实参（按配置默认值算出实际文案）"""
    java = open(os.path.join(JAVA, "item", "TacticalChipItem.java"), encoding="utf-8").read()
    calls = []
    for m in re.finditer(r"Text\.translatable\(", java):
        i, depth = m.end(), 1
        while depth:
            depth += java[i] == "("
            depth -= java[i] == ")"
            i += 1
        blob = java[m.end():i - 1]
        key = blob.split('"')[1]
        args = split_args(blob[len('"' + key + '"'):].lstrip(","))
        values = []
        for a in args:
            mm = re.match(r"(percent|number|decimal|String\.valueOf)\((.+)\)$", a)
            field = (mm.group(2) if mm else a)
            field = field[2:] if field.startswith("c.") else field
            kind = {"String.valueOf": "string"}.get(mm.group(1), mm.group(1)) if mm else "number"
            values.append(render(kind, CFG[field]))
        calls.append((key, values))
    return calls


def width(text):
    return sum(9 if ord(ch) > 0x2E7F else 6 for ch in text)


def main():
    problems = 0
    tables = {}
    for loc in ("zh_cn", "en_us"):
        tables[loc] = json.load(open(os.path.join(LANG, loc + ".json"), encoding="utf-8"))
    chips = {loc: {k: v for k, v in table.items() if ".tacz_gun_level.chip." in k}
             for loc, table in tables.items()}
    if set(chips["zh_cn"]) != set(chips["en_us"]):
        print("KEY SET MISMATCH", sorted(set(chips["zh_cn"]) ^ set(chips["en_us"])))
        problems += 1

    calls = tooltip_calls()
    called = {key for key, _ in calls}
    missing = sorted(set(chips["zh_cn"]) - called)
    extra = sorted(called - set(chips["zh_cn"]))
    # msg.*.chip.trigger 不是 tooltip 行，忽略这类误报
    missing = [k for k in missing if ".chip.trigger" not in k]
    if missing or extra:
        print("JAVA vs LANG MISMATCH missing=%s extra=%s" % (missing, extra))
        problems += 1

    for key, values in sorted(calls):
        for loc in ("zh_cn", "en_us"):
            text = chips[loc][key]
            used = [int(m.group(1)) - 1 for m in re.finditer(r"%(\d)\$s", text)]
            if len(values) < max(used, default=-1) + 1:
                print("TOO FEW ARGS %s[%s] needs %d has %d"
                      % (key, loc, max(used) + 1, len(values)))
                problems += 1
            if used and sorted(set(used)) != list(range(len(values))):
                print("ARG INDEX GAP %s[%s] used=%s args=%d"
                      % (key, loc, used, len(values)))
                problems += 1
            rendered = text
            for idx, value in enumerate(values):
                rendered = rendered.replace("%%%d$s" % (idx + 1), value)
            px = width(rendered)
            if px > MAX_WIDTH:
                print("TOO WIDE %s[%s] %dpx: %s" % (key, loc, px, rendered))
                problems += 1

    per_chip = {}
    for key in chips["zh_cn"]:
        per_chip.setdefault(key.split(".chip.")[1].rsplit(".", 1)[0], 0)
        per_chip[key.split(".chip.")[1].rsplit(".", 1)[0]] += 1
    print("chips=%d lines=%s" % (len(per_chip),
                                 " ".join("%s:%d" % kv for kv in sorted(per_chip.items()))))
    print("tooltip calls=%d zh=%d en=%d problems=%d"
          % (len(calls), len(chips["zh_cn"]), len(chips["en_us"]), problems))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
