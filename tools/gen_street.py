#!/usr/bin/env python3
"""Assets for the Smart Ceiling Fan, Road Barrier and Traffic Cone.
Standalone and safe to re-run: it only writes these three blocks' files and merges lang/tags.
Run from the project root:  python3 tools/gen_street.py   (needs Pillow)"""
import json, os, random
from PIL import Image

MOD = "cc_furniture"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "common", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", MOD)
DATA = os.path.join(ROOT, "data", MOD)
FACES = ("north", "east", "south", "west", "up", "down")
NAMES = {"ceiling_fan": "Smart Ceiling Fan", "road_barrier": "Road Barrier", "traffic_cone": "Traffic Cone"}


def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(obj, indent=2) + "\n")


def T(name):
    return f"{MOD}:block/{name}"


def texture(name, colour_at, seed):
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            n = rnd.randint(-5, 5)
            im.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in colour_at(x, y)) + (255,))
    im.save(os.path.join(ASSETS, "textures", "block", name + ".png"))


def cube(frm, to, tex, uv=False):
    el = {"from": frm, "to": to, "faces": {f: {"texture": "#" + tex} for f in FACES}}
    if uv:  # needed where an element leaves the 0..16 range
        for face in el["faces"].values():
            face["uv"] = [0, 0, 16, 16]
    return el


def model(name, textures, elements, display=None):
    m = {"parent": "minecraft:block/block", "textures": textures, "elements": elements}
    if display:
        m["display"] = display
    wj(os.path.join(ASSETS, "models", "block", name + ".json"), m)


def item(name, parent):
    wj(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": f"{MOD}:block/{parent}"})


def textures():
    orange, white = (240, 105, 20), (238, 240, 236)
    texture("mat_safety_orange", lambda x, y: orange, 301)
    texture("mat_reflective_white", lambda x, y: white, 302)
    texture("mat_amber", lambda x, y: (255, 196, 40) if 4 <= x < 12 else (232, 160, 20), 303)
    # diagonal stripes, period 8, so neighbouring barriers line up
    texture("mat_barrier_stripes", lambda x, y: orange if (x + y) % 8 < 4 else white, 304)


def fan_models():
    for lit in (False, True):
        body = [
            cube([5, 15, 5], [11, 16, 11], "m"),                 # ceiling canopy
            cube([7.25, 12, 7.25], [8.75, 15, 8.75], "m"),       # down rod
            cube([5, 9, 5], [11, 12, 11], "b"),                  # motor housing
            cube([5.5, 8.5, 5.5], [10.5, 9, 10.5], "m"),         # light rim
            cube([6, 7, 6], [10, 8.5, 10], "l"),                 # lamp
            cube([7.5, 10, 4.75], [8.5, 11, 5], "led"),          # "smart" indicator
        ]
        tex = {"m": T("mat_steel"), "b": T("mat_black"), "l": T("mat_bulb_on" if lit else "mat_bulb_off"),
               "led": T("mat_led_green"), "particle": T("mat_steel")}
        model("ceiling_fan_on" if lit else "ceiling_fan", tex, body)
        if not lit:
            # the inventory model also has blades; in the world the renderer draws them
            blades = [
                cube([-7, 10.3, 6.25], [3, 10.7, 9.75], "w", True),
                cube([13, 10.3, 6.25], [23, 10.7, 9.75], "w", True),
                cube([6.25, 10.3, -7], [9.75, 10.7, 3], "w", True),
                cube([6.25, 10.3, 13], [9.75, 10.7, 23], "w", True),
                cube([3, 10.25, 7.5], [5, 10.75, 8.5], "m"),
                cube([11, 10.25, 7.5], [13, 10.75, 8.5], "m"),
                cube([7.5, 10.25, 3], [8.5, 10.75, 5], "m"),
                cube([7.5, 10.25, 11], [8.5, 10.75, 13], "m"),
            ]
            small = {"rotation": [30, 225, 0], "translation": [0, -1, 0], "scale": [0.42, 0.42, 0.42]}
            model("ceiling_fan_item", dict(tex, w=T("mat_wood")), body + blades, {"gui": small})
    item("ceiling_fan", "ceiling_fan_item")
    wj(os.path.join(ASSETS, "blockstates", "ceiling_fan.json"), {"variants": {
        "lit=false": {"model": T("ceiling_fan")}, "lit=true": {"model": T("ceiling_fan_on")}}})


def barrier_model():
    els = [
        cube([1.5, 0, 3], [4, 1.5, 13], "b"),                    # feet
        cube([12, 0, 3], [14.5, 1.5, 13], "b"),
        cube([2, 1.5, 7], [3.5, 14, 9], "m"),                    # posts
        cube([12.5, 1.5, 7], [14, 14, 9], "m"),
        cube([0, 10, 6.75], [16, 14, 9.25], "s"),                # striped boards
        cube([0, 4.5, 6.75], [16, 7.5, 9.25], "s"),
        cube([6.5, 14, 7], [9.5, 14.5, 9], "b"),                 # warning lamp
        cube([7, 14.5, 7.25], [9, 16, 8.75], "a"),
    ]
    model("road_barrier", {"b": T("mat_black"), "m": T("mat_steel"), "s": T("mat_barrier_stripes"),
                           "a": T("mat_amber"), "particle": T("mat_barrier_stripes")}, els)
    item("road_barrier", "road_barrier")
    wj(os.path.join(ASSETS, "blockstates", "road_barrier.json"), {"variants": {
        f"facing={f}": {"model": T("road_barrier"), "y": y}
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})


def cone_model():
    els = [
        cube([2.5, 0, 2.5], [13.5, 1.5, 13.5], "b"),             # rubber base
        cube([4.5, 1.5, 4.5], [11.5, 4.5, 11.5], "o"),
        cube([5, 4.5, 5], [11, 7.5, 11], "w"),                   # lower reflective band
        cube([5.5, 7.5, 5.5], [10.5, 9.5, 10.5], "o"),
        cube([6, 9.5, 6], [10, 11.5, 10], "w"),                  # upper reflective band
        cube([6.5, 11.5, 6.5], [9.5, 14, 9.5], "o"),
        cube([7, 14, 7], [9, 15.5, 9], "o"),
    ]
    model("traffic_cone", {"b": T("mat_black"), "o": T("mat_safety_orange"), "w": T("mat_reflective_white"),
                           "particle": T("mat_safety_orange")}, els)
    item("traffic_cone", "traffic_cone")
    wj(os.path.join(ASSETS, "blockstates", "traffic_cone.json"), {"variants": {"": {"model": T("traffic_cone")}}})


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
    recipe("ceiling_fan", [" I ", "PRP", " G "], {"I": m + "iron_ingot", "P": "#minecraft:planks",
                                                  "R": m + "redstone", "G": m + "glowstone_dust"})
    recipe("road_barrier", ["OWO", "PPP", "I I"], {"O": m + "orange_dye", "W": m + "white_dye",
                                                   "P": "#minecraft:planks", "I": m + "iron_ingot"}, 4)
    recipe("traffic_cone", [" T ", " W ", "TTT"], {"T": m + "orange_terracotta", "W": m + "white_dye"}, 4)
    for n in NAMES:
        wj(os.path.join(DATA, "loot_tables", "blocks", n + ".json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                       "entries": [{"type": "minecraft:item", "name": f"{MOD}:{n}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    tag = os.path.join(ROOT, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    values = json.load(open(tag, encoding="utf-8"))["values"]
    values += [f"{MOD}:{n}" for n in ("ceiling_fan", "road_barrier") if f"{MOD}:{n}" not in values]
    wj(tag, {"replace": False, "values": values})
    lang_path = os.path.join(ASSETS, "lang", "en_us.json")
    lang = json.load(open(lang_path, encoding="utf-8"))
    lang.update({f"block.{MOD}.{n}": title for n, title in NAMES.items()})
    wj(lang_path, lang)


if __name__ == "__main__":
    textures()
    fan_models()
    barrier_model()
    cone_model()
    data()
    print("street assets written")
