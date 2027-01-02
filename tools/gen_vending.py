#!/usr/bin/env python3
"""Assets for the Vending Machine (reuses the existing mat_* textures).
Standalone and safe to re-run: it only writes this block's files and merges lang/tags.
Run from the project root:  python3 tools/gen_vending.py   (needs Pillow)"""
import json, os
from PIL import Image, ImageDraw

MOD = "cc_furniture"
NAME = "vending_machine"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "common", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", MOD)
DATA = os.path.join(ROOT, "data", MOD)
FACES = ("north", "east", "south", "west", "up", "down")


def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(obj, indent=2) + "\n")


def T(name):
    return f"{MOD}:block/{name}"


def cube(frm, to, tex):
    return {"from": frm, "to": to, "faces": {f: {"texture": "#" + tex} for f in FACES}}


TEXTURES = {"r": T("mat_toolbox_red"), "k": T("mat_black"), "m": T("mat_steel"), "w": T("mat_reflective_white"),
            "a": T("mat_amber"), "g": T("mat_btn_green"), "b": T("mat_bottle_blue"), "d": T("mat_btn_red"),
            "particle": T("mat_toolbox_red")}


def shelf(y, colours):
    els = [cube([2, y, 1.5], [11, y + 0.5, 3], "m")]
    for i, c in enumerate(colours):
        els.append(cube([2.6 + i * 2.9, y + 0.5, 1.8], [4.6 + i * 2.9, y + 3.5, 3], c))
    return els


def lower():
    return [
        cube([0, 0, 3], [16, 16, 16], "r"),            # cabinet
        cube([0, 0, 1], [16, 2, 3], "k"),              # plinth
        cube([0, 2, 1], [2, 16, 3], "r"),              # left frame
        cube([11, 2, 1], [16, 16, 3], "r"),            # control column
        cube([2, 2, 1], [11, 8, 3], "r"),              # panel under the window
        cube([3, 3, 0.7], [10, 6.5, 1], "k"),          # pickup flap
        cube([3.5, 5.5, 0.5], [9.5, 6, 0.7], "m"),
        cube([12, 10, 0.6], [15, 14, 1], "m"),         # coin plate
        cube([13.25, 11, 0.4], [13.75, 13, 0.6], "k"),
        cube([12.5, 6, 0.6], [14.5, 8, 1], "k"),       # coin return
        cube([2, 8, 2.8], [11, 16, 3], "k"),           # window back
    ] + shelf(8, "bgd") + shelf(12, "awb")


def upper():
    return [
        cube([0, 0, 3], [16, 16, 16], "r"),
        cube([0, 0, 1], [2, 12, 3], "r"),
        cube([11, 0, 1], [16, 12, 3], "r"),
        cube([0, 12, 1], [16, 16, 3], "r"),            # header
        cube([2, 12.75, 0.7], [14, 15.25, 1], "w"),    # lit sign
        cube([12, 8, 0.6], [15, 10, 1], "k"),          # display
        cube([12.25, 8.5, 0.5], [14.75, 9.5, 0.6], "g"),
        cube([2, 0, 2.8], [11, 12, 3], "k"),
    ] + shelf(0, "dab") + shelf(4, "gdw") + shelf(8, "wga") + [
        cube([x, y, 0.6], [x + 1, y + 1, 1], "m") for x in (12.25, 13.75) for y in (3, 4.5, 6)]


def model(name, elements, display=None):
    m = {"parent": "minecraft:block/block", "textures": TEXTURES, "elements": elements}
    if display:
        m["display"] = display
    wj(os.path.join(ASSETS, "models", "block", name + ".json"), m)


def models():
    model(NAME + "_lower", lower())
    model(NAME + "_upper", upper())
    whole = lower()
    for el in upper():
        el["from"][1] += 16
        el["to"][1] += 16
        for face in el["faces"].values():
            face["uv"] = [0, 0, 16, 16]
        whole.append(el)
    model(NAME + "_item", whole, {
        "gui": {"rotation": [30, 225, 0], "translation": [0, -3.25, 0], "scale": [0.42, 0.42, 0.42]},
        "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
        "fixed": {"translation": [0, -4, 0], "scale": [0.5, 0.5, 0.5]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.25, 0.25, 0.25]},
        "firstperson_righthand": {"rotation": [0, 135, 0], "scale": [0.25, 0.25, 0.25]}})
    wj(os.path.join(ASSETS, "models", "item", NAME + ".json"), {"parent": T(NAME + "_item")})
    wj(os.path.join(ASSETS, "blockstates", NAME + ".json"), {"variants": {
        f"facing={f},half={h}": {"model": T(f"{NAME}_{h}"), "y": y}
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for h in ("lower", "upper")}})


def gui(name, height, slots):
    """A vanilla-style panel. slots are the (x, y) item positions used by the screen handler."""
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, 175, height - 1], fill=(198, 198, 198, 255), outline=(0, 0, 0, 255))
    d.line([1, 1, 174, 1], fill=(255, 255, 255, 255))
    d.line([1, 1, 1, height - 2], fill=(255, 255, 255, 255))
    d.line([174, 2, 174, height - 2], fill=(85, 85, 85, 255))
    d.line([2, height - 2, 174, height - 2], fill=(85, 85, 85, 255))
    for x, y in slots:
        d.rectangle([x - 1, y - 1, x + 16, y + 16], fill=(139, 139, 139, 255))
        d.line([x - 1, y - 1, x + 15, y - 1], fill=(55, 55, 55, 255))
        d.line([x - 1, y - 1, x - 1, y + 15], fill=(55, 55, 55, 255))
        d.line([x, y + 16, x + 16, y + 16], fill=(255, 255, 255, 255))
        d.line([x + 16, y, x + 16, y + 16], fill=(255, 255, 255, 255))
    im.save(os.path.join(ASSETS, "textures", "gui", name + ".png"))


def row(y):
    return [(8 + c * 18, y) for c in range(9)]


def guis():
    # shop: product and currency slot in each 54 x 36 cell (see VendingShopScreenHandler)
    shop = [(7 + (i % 3) * 54 + dx, 17 + (i // 3) * 36 + 1) for i in range(9) for dx in (9, 31)]
    gui("vending_shop", 222, shop + row(140) + row(158) + row(176) + row(198))
    gui("vending_owner", 236, row(18) + row(36) + row(54) + row(76) + row(123)
        + row(154) + row(172) + row(190) + row(212))


def data():
    full = f"{MOD}:{NAME}"
    wj(os.path.join(DATA, "recipes", NAME + ".json"), {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["IGI", "IGI", "IRI"],
        "key": {"I": {"item": "minecraft:iron_ingot"}, "G": {"item": "minecraft:glass"},
                "R": {"item": "minecraft:redstone"}},
        "result": {"item": full}})
    wj(os.path.join(DATA, "loot_tables", "blocks", NAME + ".json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                   "entries": [{"type": "minecraft:item", "name": full}],
                   "conditions": [
                       {"condition": "minecraft:block_state_property", "block": full,
                        "properties": {"half": "lower"}},
                       {"condition": "minecraft:survives_explosion"}]}]})
    tag = os.path.join(ROOT, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    values = json.load(open(tag, encoding="utf-8"))["values"]
    if full not in values:
        values.append(full)
    wj(tag, {"replace": False, "values": values})
    lang_path = os.path.join(ASSETS, "lang", "en_us.json")
    lang = json.load(open(lang_path, encoding="utf-8"))
    lang.update({
        f"block.{MOD}.{NAME}": "Vending Machine",
        f"container.{MOD}.{NAME}": "Vending Machine",
        f"container.{MOD}.{NAME}_owner": "Restock & Prices",
        f"gui.{MOD}.vending.buy": "Buy",
        f"gui.{MOD}.vending.clear": "Off",
        f"gui.{MOD}.vending.price": "Price %s",
        f"gui.{MOD}.vending.earnings": "Earnings",
        f"message.{MOD}.vending_not_owner": "Only the owner can manage this machine.",
        f"message.{MOD}.vending_sold_out": "Sold out.",
        f"message.{MOD}.vending_no_price": "That item isn't for sale yet.",
        f"message.{MOD}.vending_cannot_afford": "You can't afford that.",
        f"message.{MOD}.vending_full": "The machine can't take more payment. Tell the owner!",
    })
    wj(lang_path, lang)


if __name__ == "__main__":
    models()
    guis()
    data()
    print("vending machine assets written")
