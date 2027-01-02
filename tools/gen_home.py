#!/usr/bin/env python3
"""Assets for the Floor Lamp, Toolbox, Wall Shelf, Blinds and Armchair.
Standalone and safe to re-run: it only writes these files and merges lang/tags.
Run from the project root:  python3 tools/gen_home.py   (needs Pillow)"""
import json, os, random
from PIL import Image

MOD = "cc_furniture"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "common", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", MOD)
DATA = os.path.join(ROOT, "data", MOD)
FACES = ("north", "east", "south", "west", "up", "down")
YROT = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(obj, indent=2) + "\n")


def T(name):
    return f"{MOD}:block/{name}"


def texture(name, base, seed, noise=5):
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            n = rnd.randint(-noise, noise)
            im.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in base) + (255,))
    im.save(os.path.join(ASSETS, "textures", "block", name + ".png"))


def cube(frm, to, tex):
    el = {"from": frm, "to": to, "faces": {f: {"texture": "#" + tex} for f in FACES}}
    if any(c < 0 or c > 16 for c in frm + to):  # automatic UVs would leave the texture
        for face in el["faces"].values():
            face["uv"] = [0, 0, 16, 16]
    return el


def model(name, textures, elements, display=None):
    textures = {k: T(v) for k, v in textures.items()}
    textures["particle"] = next(iter(textures.values()))
    m = {"parent": "minecraft:block/block", "textures": textures, "elements": elements}
    if display:
        m["display"] = display
    wj(os.path.join(ASSETS, "models", "block", name + ".json"), m)


def item(name, parent=None):
    wj(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": T(parent or name)})


def state(name, variants):
    wj(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": variants})


def facing_state(name):
    state(name, {f"facing={f}": {"model": T(name), "y": y} for f, y in YROT})


def floor_lamp():
    for on in (False, True):
        s = "_on" if on else ""
        tex = {"m": "mat_black", "b": "mat_brass", "s": "mat_shade_on" if on else "mat_shade_off",
               "l": "mat_bulb_on" if on else "mat_bulb_off"}
        lower = [cube([4.5, 0, 4.5], [11.5, 1.5, 11.5], "m"), cube([7.25, 1.5, 7.25], [8.75, 16, 8.75], "b")]
        upper = [
            cube([7.25, 0, 7.25], [8.75, 5, 8.75], "b"),
            cube([6.5, 3.5, 6.5], [9.5, 6, 9.5], "l"),
            cube([3, 5, 3], [13, 9, 13], "s"),                     # stepped shade
            cube([4, 9, 4], [12, 12, 12], "s"),
            cube([5, 12, 5], [11, 14, 11], "s"),
        ]
        model("floor_lamp_lower" + s, tex, lower)
        model("floor_lamp_upper" + s, tex, upper)
    tex = {"m": "mat_black", "b": "mat_brass", "s": "mat_shade_off"}
    model("floor_lamp_item", tex, [
        cube([5, 0, 5], [11, 1, 11], "m"), cube([7.4, 1, 7.4], [8.6, 11, 8.6], "b"),
        cube([4, 10, 4], [12, 13, 12], "s"), cube([5, 13, 5], [11, 16, 11], "s")])
    item("floor_lamp", "floor_lamp_item")
    state("floor_lamp", {f"half={h},on={str(on).lower()}": {"model": T(f"floor_lamp_{h}" + ("_on" if on else ""))}
                         for h in ("lower", "upper") for on in (False, True)})


def toolbox():
    model("toolbox", {"r": "mat_toolbox_red", "k": "mat_black", "m": "mat_steel"}, [
        cube([1.5, 0, 4], [14.5, 6, 12], "r"),                     # body
        cube([1.5, 6, 4], [14.5, 6.5, 12], "k"),                   # seam
        cube([1.75, 6.5, 4.25], [14.25, 8.5, 11.75], "r"),         # lid
        cube([4.5, 8.5, 7.25], [5.5, 11, 8.75], "k"),              # handle
        cube([10.5, 8.5, 7.25], [11.5, 11, 8.75], "k"),
        cube([4.5, 10, 7.25], [11.5, 11, 8.75], "k"),
        cube([3.5, 4.5, 3.5], [5, 7.5, 4], "m"),                   # latches
        cube([11, 4.5, 3.5], [12.5, 7.5, 4], "m"),
    ])
    item("toolbox")
    facing_state("toolbox")


def shelf():
    model("wall_shelf", {"w": "mat_wood", "d": "mat_wood_dark"}, [
        cube([0, 6, 9], [16, 7.5, 16], "w"),                       # board
        cube([2, 3, 14.5], [3.5, 6, 16], "d"),                     # brackets
        cube([2, 4.8, 11], [3.5, 6, 14.5], "d"),
        cube([12.5, 3, 14.5], [14, 6, 16], "d"),
        cube([12.5, 4.8, 11], [14, 6, 14.5], "d"),
    ])
    item("wall_shelf")
    facing_state("wall_shelf")


def blinds():
    tex = {"s": "mat_slat", "m": "mat_steel", "k": "mat_black"}
    rail = [cube([0, 14.5, 13.5], [16, 16, 16], "m")]
    cords = [cube([3, 0.5, 14.3], [3.4, 14.5, 14.5], "k"), cube([12.6, 0.5, 14.3], [13, 14.5, 14.5], "k")]
    slats = [cube([0, y, 14.5], [16, y + 1.6, 15.3], "s") for y in (0.5, 2.5, 4.5, 6.5, 8.5, 10.5, 12.5)]
    model("blinds", tex, rail + slats + cords)
    bundle = [cube([0, y, 14], [16, y + 0.4, 15.8], "s") for y in (12.2, 12.8, 13.4, 14)]
    model("blinds_open", tex, rail + bundle + [cube([12.6, 6, 14.3], [13, 12.2, 14.5], "k")])
    item("blinds")
    state("blinds", {f"facing={f},open={str(o).lower()}": {"model": T("blinds_open" if o else "blinds"), "y": y}
                     for f, y in YROT for o in (False, True)})


def armchair():
    legs = [cube([x, 0, z], [x + 2, 2, z + 2], "w") for x in (1.5, 12.5) for z in (1.5, 12.5)]
    model("armchair", {"u": "mat_upholstery", "c": "mat_upholstery_light", "w": "mat_wood_dark"}, legs + [
        cube([1, 2, 1], [15, 5, 15], "u"),                         # base
        cube([4, 5, 1], [12, 7, 12], "c"),                         # seat cushion
        cube([1, 5, 1], [4, 10, 12], "u"),                         # arms
        cube([12, 5, 1], [15, 10, 12], "u"),
        cube([1, 5, 12], [15, 16, 15], "u"),                       # back
        cube([4, 7, 11], [12, 14, 12], "c"),                       # back cushion
    ])
    item("armchair")
    facing_state("armchair")


def recipe(name, pattern, key, count=1):
    result = {"item": f"{MOD}:{name}"}
    if count > 1:
        result["count"] = count
    wj(os.path.join(DATA, "recipes", name + ".json"), {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
        "key": {k: ({"tag": v[1:]} if v.startswith("#") else {"item": v}) for k, v in key.items()},
        "result": result})


def data():
    m = "minecraft:"
    I, P = m + "iron_ingot", "#minecraft:planks"
    recipe("floor_lamp", [" W ", " G ", " I "], {"W": "#minecraft:wool", "G": m + "glowstone", "I": I})
    recipe("toolbox", [" I ", "RCR", "III"], {"I": I, "R": m + "red_dye", "C": m + "chest"})
    recipe("wall_shelf", ["PPP", "S S"], {"P": "#minecraft:wooden_slabs", "S": m + "stick"}, 2)
    recipe("blinds", ["SSS", "BTB", "BBB"], {"S": m + "stick", "B": m + "bamboo", "T": m + "string"}, 4)
    recipe("armchair", ["W  ", "WWW", "P P"], {"W": "#minecraft:wool", "P": P})

    for n in ("floor_lamp", "toolbox", "wall_shelf", "blinds", "armchair"):
        entry = {"type": "minecraft:item", "name": f"{MOD}:{n}"}
        pool = {"rolls": 1.0, "bonus_rolls": 0.0, "entries": [entry],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}
        if n == "floor_lamp":
            pool["conditions"].append({"condition": "minecraft:block_state_property",
                                       "block": f"{MOD}:{n}", "properties": {"half": "lower"}})
        if n == "toolbox":  # keeps name and contents, and survives explosions like a shulker box
            entry["functions"] = [
                {"function": "minecraft:copy_name", "source": "block_entity"},
                {"function": "minecraft:copy_nbt", "source": "block_entity",
                 "ops": [{"source": "Items", "target": "BlockEntityTag.Items", "op": "replace"}]}]
            del pool["conditions"]
        wj(os.path.join(DATA, "loot_tables", "blocks", n + ".json"), {"type": "minecraft:block", "pools": [pool]})

    def merge_tag(tool, names):
        path = os.path.join(ROOT, "data", "minecraft", "tags", "blocks", "mineable", tool + ".json")
        values = json.load(open(path, encoding="utf-8"))["values"]
        values += [f"{MOD}:{n}" for n in names if f"{MOD}:{n}" not in values]
        wj(path, {"replace": False, "values": values})

    merge_tag("pickaxe", ("floor_lamp", "toolbox"))
    merge_tag("axe", ("wall_shelf", "blinds", "armchair"))

    path = os.path.join(ASSETS, "lang", "en_us.json")
    lang = json.load(open(path, encoding="utf-8"))
    lang.update({f"block.{MOD}.floor_lamp": "Floor Lamp", f"block.{MOD}.toolbox": "Toolbox",
                 f"container.{MOD}.toolbox": "Toolbox", f"block.{MOD}.wall_shelf": "Wall Shelf",
                 f"block.{MOD}.blinds": "Blinds", f"block.{MOD}.armchair": "Armchair"})
    wj(path, lang)


if __name__ == "__main__":
    texture("mat_toolbox_red", (178, 36, 32), 501)
    texture("mat_upholstery", (44, 112, 118), 502, 8)
    texture("mat_upholstery_light", (62, 138, 142), 503, 8)
    texture("mat_shade_off", (214, 200, 170), 504)
    texture("mat_shade_on", (255, 232, 168), 505, 3)
    texture("mat_slat", (232, 226, 210), 506, 3)
    floor_lamp()
    toolbox()
    shelf()
    blinds()
    armchair()
    data()
    print("home assets written")
