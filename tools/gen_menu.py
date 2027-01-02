#!/usr/bin/env python3
"""Icons, recipes and names for the menu food and drinks, and models and data for the dining furniture.
Standalone and safe to re-run (needs Pillow). Run from the project root:  python3 tools/gen_menu.py"""
import json, os
from PIL import Image, ImageDraw
import gen_climate as g

ITEMS = {"pancakes": "Pancakes", "popcorn": "Popcorn", "ice_cream": "Ice Cream", "pasta": "Pasta",
         "meatball_pasta": "Meatball Pasta", "donut": "Donut", "dango": "Dango", "brownie": "Brownie",
         "hot_dog": "Hot Dog", "taco": "Taco", "lemonade": "Lemonade", "milkshake": "Milkshake", "soda": "Soda Drink"}
BLOCKS = {"booth_seat": "Booth Seat", "front_desk": "Front Desk", "snack_counter": "Snack Counter",
          "dining_table": "Dining Table", "coffee_table": "Coffee Table"}

LINE, BUN, LIGHT = (92, 52, 24), (214, 148, 66), (240, 188, 104)
YELLOW, CREAM, WHITE = (250, 214, 92), (255, 246, 214), (236, 240, 244)
RED, PINK, GREEN = (196, 52, 40), (240, 140, 170), (108, 176, 64)
BROWN, CHOC, BLUE = (140, 84, 46), (86, 50, 30), (170, 200, 230)


def bowl(d, balls):
    d.pieslice((1, 2, 14, 14), 0, 180, fill=WHITE, outline=LINE)
    d.ellipse((2, 4, 13, 10), fill=YELLOW, outline=LINE)
    for x in (4, 6, 8, 10):
        d.line((x, 5, x + 1, 9), fill=BUN)
    for x, y in balls:
        d.ellipse((x, y, x + 3, y + 3), fill=BROWN, outline=CHOC)


def glass(d, liquid, top):
    d.polygon([(4, 4), (11, 4), (10, 14), (5, 14)], fill=liquid, outline=LINE)
    d.line((5, 5, 10, 5), fill=top)
    d.line((9, 0, 8, 6), fill=RED)


def draw(name, d):
    if name == "pancakes":
        for y in (10, 7, 4):
            d.ellipse((1, y, 14, y + 4), fill=BUN, outline=LINE)
            d.line((4, y + 1, 11, y + 1), fill=LIGHT)
        d.rectangle((6, 3, 9, 5), fill=YELLOW)
        d.line((11, 6, 11, 9), fill=CHOC)
    elif name == "popcorn":
        for x, y in ((3, 3), (6, 1), (9, 3), (5, 4), (8, 5), (11, 5), (2, 5)):
            d.ellipse((x, y, x + 3, y + 3), fill=CREAM, outline=YELLOW)
        d.polygon([(3, 7), (13, 7), (11, 15), (5, 15)], fill=WHITE, outline=LINE)
        for x in (5, 8, 11):
            d.line((x, 8, x - (x - 8) // 3, 14), fill=RED, width=1)
    elif name == "ice_cream":
        d.polygon([(4, 8), (11, 8), (8, 15), (7, 15)], fill=BUN, outline=LINE)
        d.ellipse((4, 4, 11, 10), fill=CREAM, outline=LINE)
        d.ellipse((5, 1, 10, 6), fill=PINK, outline=LINE)
    elif name == "pasta":
        bowl(d, ())
        d.point([(5, 6), (9, 7), (11, 6)], fill=GREEN)
    elif name == "meatball_pasta":
        bowl(d, ((3, 4), (9, 4), (6, 5)))
        d.point([(7, 4), (8, 4)], fill=RED)
    elif name == "donut":
        d.ellipse((1, 2, 14, 14), fill=BUN, outline=LINE)
        d.ellipse((2, 2, 13, 11), fill=PINK)
        d.ellipse((6, 6, 9, 9), fill=(0, 0, 0, 0), outline=LINE)
        d.point([(5, 4), (10, 5), (4, 8), (11, 9), (8, 3)], fill=WHITE)
    elif name == "dango":
        d.line((1, 14, 13, 2), fill=BROWN)
        for (x, y), colour in zip(((3, 8), (6, 5), (9, 2)), (GREEN, WHITE, PINK)):
            d.ellipse((x, y, x + 4, y + 4), fill=colour, outline=LINE)
    elif name == "brownie":
        d.polygon([(2, 6), (7, 3), (14, 6), (9, 9)], fill=BROWN, outline=LINE)
        d.polygon([(2, 6), (9, 9), (9, 13), (2, 10)], fill=CHOC, outline=LINE)
        d.polygon([(9, 9), (14, 6), (14, 10), (9, 13)], fill=CHOC, outline=LINE)
        d.point([(6, 5), (10, 6), (8, 7)], fill=LIGHT)
    elif name == "hot_dog":
        d.line((3, 12, 12, 3), fill=BUN, width=7)
        d.line((2, 13, 13, 2), fill=RED, width=3)
        d.line((4, 11, 11, 4), fill=YELLOW)
    elif name == "taco":
        d.pieslice((1, 3, 14, 17), 180, 360, fill=YELLOW, outline=LINE)
        for x, colour in ((3, GREEN), (5, RED), (7, BROWN), (9, GREEN), (11, RED)):
            d.ellipse((x - 1, 3 + abs(x - 7) // 2, x + 2, 6 + abs(x - 7) // 2), fill=colour)
        d.pieslice((3, 6, 12, 16), 180, 360, fill=LIGHT)
    elif name == "lemonade":
        glass(d, YELLOW, CREAM)
        d.ellipse((2, 2, 6, 6), fill=YELLOW, outline=GREEN)
    elif name == "milkshake":
        glass(d, PINK, WHITE)
        d.ellipse((4, 2, 11, 6), fill=CREAM, outline=LINE)
        d.point([(7, 1), (8, 1)], fill=RED)
    elif name == "soda":
        glass(d, CHOC, BLUE)
        d.rectangle((5, 8, 10, 10), fill=RED)


def sh(item):
    return {"item": item if ":" in item else "minecraft:" + item}


RECIPES = {   # pattern, key, how many
    "pancakes": (["M", "E", "W"], {"M": "milk_bucket", "E": "egg", "W": "wheat"}, 2),
    "popcorn": (["SSS", " P "], {"S": "wheat_seeds", "P": "paper"}, 2),
    "ice_cream": (["N", "M", "W"], {"N": "snowball", "M": "milk_bucket", "W": "wheat"}, 2),
    "pasta": (["WEW", " B "], {"W": "wheat", "E": "egg", "B": "bowl"}, 1),
    "meatball_pasta": (["B", "P"], {"B": "cooked_beef", "P": f"{g.MOD}:pasta"}, 1),
    "donut": ([" W ", "WSW", " W "], {"W": "wheat", "S": "sugar"}, 3),
    "dango": (["  W", " W ", "S  "], {"W": "wheat", "S": "stick"}, 1),
    "brownie": (["CCC", "WEW"], {"C": "cocoa_beans", "W": "wheat", "E": "egg"}, 3),
    "hot_dog": (["S", "P", "S"], {"S": f"{g.MOD}:bread_slice", "P": "cooked_porkchop"}, 1),
    "taco": (["CBC", " W "], {"C": "carrot", "B": "cooked_beef", "W": "wheat"}, 2),
    "lemonade": (["S", "Y", "G"], {"S": "sugar", "Y": "dandelion", "G": "glass_bottle"}, 1),
    "milkshake": (["S", "M", "G"], {"S": "sugar", "M": "milk_bucket", "G": "glass_bottle"}, 1),
    "soda": (["S", "B", "G"], {"S": "sugar", "B": "sweet_berries", "G": "glass_bottle"}, 1),
    "booth_seat": (["R  ", "RRR", "PPP"], {"R": "red_wool", "P": "oak_planks"}, 2),
    "front_desk": (["SSS", "PBP", "P P"], {"S": "oak_slab", "P": "oak_planks", "B": "bell"}, 1),
    "snack_counter": (["GGG", "PCP", "PPP"], {"G": "glass_pane", "P": "oak_planks", "C": "chest"}, 1),
    "dining_table": (["PPP", "F F", "F F"], {"P": "oak_planks", "F": "oak_fence"}, 1),
    "coffee_table": (["SSS", "F F"], {"S": "dark_oak_slab", "F": "dark_oak_fence"}, 1),
}

TEX = {"p": "oak_planks", "l": "stripped_oak_log", "d": "dark_oak_planks", "r": "red_wool", "w": "smooth_stone",
       "k": "black_concrete", "g": "glass", "y": "gold_block", "n": "pink_wool", "c": "yellow_wool"}
c = g.cube


def legs(x0, x1, z0, z1, top, tex):
    return [c((x, 0, z), (x + 2, top, z + 2), tex) for x in (x0, x1) for z in (z0, z1)]


# north (low z) is the side facing whoever placed the block
def elements(name):
    if name == "booth_seat":
        return [c((0, 0, 1), (16, 5, 16), "d"), c((0, 5, 0), (16, 7, 12), "r"),
                c((0, 5, 12), (16, 15, 16), "r"), c((0, 15, 12), (16, 16, 16), "d")]
    if name == "front_desk":
        return [c((0, 0, 1), (16, 14, 3), "p"), c((1, 2, 0.5), (15, 12, 1), "d"),
                c((0, 0, 3), (2, 14, 15), "p"), c((14, 0, 3), (16, 14, 15), "p"),
                c((2, 7, 3), (14, 8, 15), "l"), c((0, 14, 0), (16, 16, 16), "d"),
                c((11, 16, 3), (14, 17, 6), "y"), c((12, 17, 4), (13, 18, 5), "y")]
    if name == "snack_counter":
        return [c((0, 0, 1), (16, 9, 16), "r"), c((0, 9, 0), (16, 11, 16), "w"),
                c((1, 11, 1), (15, 16, 2), "g"), c((1, 11, 2), (2, 16, 8), "g"), c((14, 11, 2), (15, 16, 8), "g"),
                c((1, 15.5, 2), (15, 16, 8), "g"),
                c((3, 11, 3), (6, 14, 6), "c"), c((7, 11, 3), (9, 13, 6), "n"), c((10, 11, 3), (13, 14.5, 6), "l")]
    if name == "dining_table":
        return [c((0, 14, 0), (16, 16, 16), "p")] + legs(1, 13, 1, 13, 14, "l")
    return [c((0, 6, 0), (16, 8, 16), "d"), c((2, 2, 2), (14, 3, 14), "d")] + legs(1, 13, 1, 13, 6, "d")


def block_model(name, suffix, els, display=None):
    used = sorted({f["texture"][1:] for el in els for f in el["faces"].values()})
    textures = {k: "minecraft:block/" + TEX[k] for k in used}
    textures["particle"] = textures[used[0]]
    m = {"parent": "minecraft:block/block", "textures": textures, "elements": els}
    if display:
        m["display"] = display
    g.wj(os.path.join(g.ASSETS, "models", "block", name + suffix + ".json"), m)


def loot(name):
    g.wj(os.path.join(g.DATA, "loot_tables", "blocks", name + ".json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                   "entries": [{"type": "minecraft:item", "name": f"{g.MOD}:{name}"}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def main():
    for name in ITEMS:
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        draw(name, ImageDraw.Draw(im))
        im.save(os.path.join(g.ASSETS, "textures", "item", name + ".png"))
        g.wj(os.path.join(g.ASSETS, "models", "item", name + ".json"),
             {"parent": "minecraft:item/generated", "textures": {"layer0": f"{g.MOD}:item/{name}"}})
    for name in BLOCKS:
        block_model(name, "", elements(name))
        g.wj(os.path.join(g.ASSETS, "models", "item", name + ".json"), {"parent": g.T(name)})
        g.wj(os.path.join(g.ASSETS, "blockstates", name + ".json"), {"variants": {
            f"facing={f}": {"model": g.T(name), "y": y} for f, y in g.YROT}})
        loot(name)
    for name, (pattern, key, count) in RECIPES.items():
        g.wj(os.path.join(g.DATA, "recipes", name + ".json"), {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
            "key": {k: sh(v) for k, v in key.items()},
            "result": {"item": f"{g.MOD}:{name}", "count": count}})
    tag = os.path.join(g.ROOT, "data", "minecraft", "tags", "blocks", "mineable", "axe.json")
    with open(tag, encoding="utf-8") as f:
        values = json.load(f)["values"]
    values += [f"{g.MOD}:{n}" for n in BLOCKS if f"{g.MOD}:{n}" not in values]
    g.wj(tag, {"replace": False, "values": values})
    path = os.path.join(g.ASSETS, "lang", "en_us.json")
    with open(path, encoding="utf-8") as f:
        lang = json.load(f)
    lang.update({f"item.{g.MOD}.{k}": v for k, v in ITEMS.items()})
    lang.update({f"block.{g.MOD}.{k}": v for k, v in BLOCKS.items()})
    lang.update({
        f"container.{g.MOD}.snack_counter": "Snack Counter",
        f"gui.{g.MOD}.server.max_items": "Max %s",
        f"message.{g.MOD}.order_max_items": "This restaurant allows %s item(s) per order.",
    })
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(lang, indent=2) + "\n")
    print("menu assets written")


if __name__ == "__main__":
    main()
