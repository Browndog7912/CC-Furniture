#!/usr/bin/env python3
"""Assets for the Washing Machine, Drinking Fountain and water bottles.
Standalone and safe to re-run: it only writes these files and merges lang/tags.
Run from the project root:  python3 tools/gen_water.py   (needs Pillow)"""
import json, os, random
from PIL import Image

MOD = "cc_furniture"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "common", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", MOD)
DATA = os.path.join(ROOT, "data", MOD)
FACES = ("north", "east", "south", "west", "up", "down")
BOTTLES = ("reusable_water_bottle", "disposable_water_bottle")
YROT = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(obj, indent=2) + "\n")


def T(name):
    return f"{MOD}:block/{name}"


def texture(name, base, seed, noise=4):
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            n = rnd.randint(-noise, noise)
            im.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in base) + (255,))
    im.save(os.path.join(ASSETS, "textures", "block", name + ".png"))


def cube(frm, to, tex):
    return {"from": frm, "to": to, "faces": {f: {"texture": "#" + tex} for f in FACES}}


def model(kind, name, textures, elements, display=None):
    m = {"parent": "minecraft:block/block", "textures": textures, "elements": elements}
    if display:
        m["display"] = display
    wj(os.path.join(ASSETS, "models", kind, name + ".json"), m)


def item_of_block(name):
    wj(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": T(name)})


def washer():
    for running in (False, True):
        name = "washing_machine_on" if running else "washing_machine"
        els = [
            cube([0, 0, 1], [16, 16, 16], "w"),                    # cabinet
            cube([0, 11.5, 0], [16, 16, 1], "w"),                  # control panel
            cube([2, 12.5, -0.4], [5, 14.5, 0], "g"),              # START button
            cube([7, 12.5, -0.2], [10, 14.5, 0], "k"),             # display
            cube([11.5, 12.5, -0.6], [13.5, 14.5, 0], "m"),        # dial
            cube([4.5, 9.5, 0], [11.5, 11, 1], "m"),               # porthole ring
            cube([4.5, 1.5, 0], [11.5, 3, 1], "m"),
            cube([2.5, 4, 0], [4, 8.5, 1], "m"),
            cube([12, 4, 0], [13.5, 8.5, 1], "m"),
            cube([3, 8.5, 0], [5, 10, 1], "m"),
            cube([11, 8.5, 0], [13, 10, 1], "m"),
            cube([3, 2.5, 0], [5, 4, 1], "m"),
            cube([11, 2.5, 0], [13, 4, 1], "m"),
            cube([4, 3, 0.7], [12, 9.5, 1], "d"),                  # drum glass
        ]
        model("block", name, {"w": T("mat_appliance_white"), "m": T("mat_steel"), "k": T("mat_black"),
                              "g": T("mat_btn_green"), "d": T("mat_water" if running else "mat_black"),
                              "particle": T("mat_appliance_white")}, els)
    item_of_block("washing_machine")
    wj(os.path.join(ASSETS, "blockstates", "washing_machine.json"), {"variants": {
        f"facing={f},running={str(r).lower()}": {"model": T("washing_machine_on" if r else "washing_machine"), "y": y}
        for f, y in YROT for r in (False, True)}})


def fountain():
    els = [
        cube([4.5, 0, 5], [11.5, 1, 12], "k"),                     # foot
        cube([5.5, 1, 6], [10.5, 11, 11], "m"),                    # pedestal
        cube([3, 11, 3], [13, 12, 13], "m"),                       # basin floor
        cube([3, 12, 3], [13, 13.5, 4], "m"),                      # rim
        cube([3, 12, 12], [13, 13.5, 13], "m"),
        cube([3, 12, 4], [4, 13.5, 12], "m"),
        cube([12, 12, 4], [13, 13.5, 12], "m"),
        cube([4, 12, 4], [12, 12.25, 12], "a"),                    # water in the basin
        cube([7, 12, 10.5], [9, 15, 12], "m"),                     # spout
        cube([7.25, 14, 9], [8.75, 15, 10.5], "m"),
        cube([7.6, 12.25, 8.4], [8.4, 14.6, 9.2], "a"),            # stream
        cube([7, 11.25, 2.5], [9, 12.75, 3], "g"),                 # push button
    ]
    model("block", "drinking_fountain", {"m": T("mat_steel"), "k": T("mat_black"), "a": T("mat_water"),
                                         "g": T("mat_btn_green"), "particle": T("mat_steel")}, els)
    item_of_block("drinking_fountain")
    wj(os.path.join(ASSETS, "blockstates", "drinking_fountain.json"), {"variants": {
        f"facing={f}": {"model": T("drinking_fountain"), "y": y} for f, y in YROT}})


def bottles():
    held = {"gui": {"rotation": [30, 45, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]}}
    model("item", "reusable_water_bottle",
          {"b": T("mat_bottle_blue"), "m": T("mat_steel"), "k": T("mat_black"), "particle": T("mat_bottle_blue")}, [
              cube([5.5, 0, 5.5], [10.5, 1, 10.5], "m"),
              cube([5.5, 1, 5.5], [10.5, 11, 10.5], "b"),          # body
              cube([6, 11, 6], [10, 12.5, 10], "m"),               # shoulder
              cube([6.5, 12.5, 6.5], [9.5, 15, 9.5], "k"),         # screw cap
          ], held)
    model("item", "disposable_water_bottle",
          {"p": T("mat_bottle_plastic"), "l": T("mat_bottle_blue"), "particle": T("mat_bottle_plastic")}, [
              cube([6, 0, 6], [10, 4, 10], "p"),
              cube([5.75, 4, 5.75], [10.25, 8, 10.25], "l"),       # label
              cube([6, 8, 6], [10, 11, 10], "p"),
              cube([6.75, 11, 6.75], [9.25, 13, 9.25], "p"),       # neck
              cube([6.5, 13, 6.5], [9.5, 14.5, 9.5], "l"),         # cap
          ], held)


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
    I = m + "iron_ingot"
    recipe("washing_machine", ["IRI", "IGI", "IBI"], {"I": I, "R": m + "redstone", "G": m + "glass", "B": m + "bucket"})
    recipe("drinking_fountain", [" H ", "IWI", " I "], {"H": m + "tripwire_hook", "I": I, "W": m + "water_bucket"})
    recipe("reusable_water_bottle", [" N ", "IBI", " I "], {"N": m + "iron_nugget", "I": I, "B": m + "glass_bottle"})
    recipe("disposable_water_bottle", [" C ", "PWP", " P "],
           {"C": "#minecraft:wooden_buttons", "P": m + "glass_pane", "W": m + "water_bucket"}, 3)
    for n in ("washing_machine", "drinking_fountain"):
        wj(os.path.join(DATA, "loot_tables", "blocks", n + ".json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                       "entries": [{"type": "minecraft:item", "name": f"{MOD}:{n}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

    def merge_tag(path, new):
        values = json.load(open(path, encoding="utf-8"))["values"] if os.path.exists(path) else []
        values += [v for v in new if v not in values]
        wj(path, {"replace": False, "values": values})

    merge_tag(os.path.join(ROOT, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json"),
              [f"{MOD}:washing_machine", f"{MOD}:drinking_fountain"])
    # Tough As Nails reads these; they are ignored when it is not installed
    tan = os.path.join(ROOT, "data", "toughasnails", "tags", "items")
    drinks = [f"{MOD}:{n}" for n in BOTTLES]
    merge_tag(os.path.join(tan, "thirst", "5_thirst_drinks.json"), drinks)
    merge_tag(os.path.join(tan, "hydration", "40_hydration_drinks.json"), drinks)

    lang_path = os.path.join(ASSETS, "lang", "en_us.json")
    lang = json.load(open(lang_path, encoding="utf-8"))
    p = f"message.{MOD}."
    lang.update({
        f"block.{MOD}.washing_machine": "Washing Machine",
        f"container.{MOD}.washing_machine": "Washing Machine",
        f"block.{MOD}.drinking_fountain": "Drinking Fountain",
        f"item.{MOD}.reusable_water_bottle": "Reusable Water Bottle",
        f"item.{MOD}.disposable_water_bottle": "Disposable Water Bottle",
        f"tooltip.{MOD}.drinks": "Drinks: %s/%s",
        p + "washer_started": "Wash cycle started.",
        p + "washer_busy": "The washing machine is already running.",
        p + "washer_no_water": "The washing machine needs water (use a water bucket on it).",
        p + "washer_empty": "Put something in the washing machine first.",
        p + "washer_filled": "Washing machine tank filled.",
        p + "washer_full": "The washing machine tank is already full.",
        p + "fountain_off": "The fountain is switched off.",
        p + "fountain_not_thirsty": "You're not thirsty.",
        p + "fountain_tan_error": "Couldn't reach Tough As Nails (see the game log).",
        p + "bottle_full": "The bottle is already full.",
    })
    wj(lang_path, lang)


if __name__ == "__main__":
    texture("mat_appliance_white", (232, 235, 238), 401)
    texture("mat_bottle_blue", (52, 132, 214), 402, 6)
    texture("mat_bottle_plastic", (182, 222, 244), 403, 8)
    washer()
    fountain()
    bottles()
    data()
    print("water assets written")
