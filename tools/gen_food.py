#!/usr/bin/env python3
"""Flat icons, models, recipes and names for the Pizza, Burger, Fries and Chicken Sandwich.
Standalone and safe to re-run (needs Pillow). Run from the project root:  python3 tools/gen_food.py"""
import json, os
from PIL import Image
import gen_climate as g

NAMES = {"pizza": "Pizza", "burger": "Burger", "fries": "Fries", "chicken_sandwich": "Chicken Sandwich"}

COLORS = {
    "o": (92, 52, 24), "c": (214, 148, 66), "C": (240, 188, 104), "y": (250, 214, 92), "Y": (255, 236, 140),
    "r": (190, 48, 36), "R": (228, 82, 58), "g": (88, 160, 58), "G": (138, 200, 84), "m": (110, 60, 34),
    "M": (146, 86, 50), "w": (246, 232, 200), "s": (255, 246, 214), "k": (150, 34, 30),
}

ART = {
    "pizza": [
        "................",
        "..oooooooooooo..",
        ".oCCCCCCCCCCCCo.",
        ".occccccccccccco",
        "..oyRRyyYyyyyo..",
        "..oyrryyyyRRyo..",
        "...oyyyYyyrro...",
        "...oyygyyyyyo...",
        "....oyyyRRyo....",
        "....oYyyrryo....",
        ".....oyyyyo.....",
        ".....oyRgyo.....",
        "......oyyo......",
        "......oyyo......",
        ".......oo.......",
        "................",
    ],
    "burger": [
        "................",
        ".....oooooo.....",
        "...ooCCCsCCoo...",
        "..oCsCCCCCCsCo..",
        ".oCCCCCsCCCCCCo.",
        ".occcccccccccco.",
        ".gGGgGGGgGGgGGg.",
        "..RRRRRRRRRRRR..",
        ".yyyyyyyyyyyyyy.",
        ".oMmMMmMMmMMmMo.",
        ".ommmmmmmmmmmmo.",
        "..gggggggggggg..",
        ".oCCCCCCCCCCCCo.",
        ".occcccccccccco.",
        "..oooooooooooo..",
        "................",
    ],
    "fries": [
        "................",
        ".....oo..oo.....",
        "..oo.yYooYyo.oo.",
        "..oYooyyoyYooYo.",
        "..oyYoYyoyyoyYo.",
        "...oyoyyoYyoyo..",
        "..ooyoyYoyyoyoo.",
        "..oRRyRRyRRRRRo.",
        "..oRRRRRRRRRRRo.",
        "...oRRRwwwRRRo..",
        "...orRwwwwwRro..",
        "...orRRwwwRRro..",
        "....orRRRRRro...",
        "....okkkkkkko...",
        ".....ooooooo....",
        "................",
    ],
    "chicken_sandwich": [
        "................",
        "................",
        "....oooooooo....",
        "..ooCCCCCCCCoo..",
        ".oCCsCCCCCsCCCo.",
        ".occcccccccccco.",
        ".gGgGGgGGGgGGgG.",
        "..owwwwwwwwwwo..",
        ".oMccMcccMccMco.",
        ".ocMcccMcccMccM.",
        "..oRRooRRRooRo..",
        ".gGGgGgGGgGgGGg.",
        ".oCCCCCCCCCCCCo.",
        ".occcccccccccco.",
        "..oooooooooooo..",
        "................",
    ],
}

RECIPES = {   # pattern, key, how many
    "pizza": (["MBM", "WWW"], {"M": "minecraft:brown_mushroom", "B": "minecraft:beetroot", "W": "minecraft:wheat"}, 1),
    "burger": (["S", "B", "S"], {"S": f"{g.MOD}:bread_slice", "B": "minecraft:cooked_beef"}, 1),
    "fries": (["P P", " P "], {"P": "minecraft:baked_potato"}, 2),
    "chicken_sandwich": (["S", "C", "S"], {"S": f"{g.MOD}:bread_slice", "C": "minecraft:cooked_chicken"}, 1),
}


def main():
    for name, rows in ART.items():
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), name
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != ".":
                    im.putpixel((x, y), COLORS[ch] + (255,))
        path = os.path.join(g.ASSETS, "textures", "item", f"{name}.png")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        im.save(path)
        g.wj(os.path.join(g.ASSETS, "models", "item", f"{name}.json"),
             {"parent": "minecraft:item/generated", "textures": {"layer0": f"{g.MOD}:item/{name}"}})
        pattern, key, count = RECIPES[name]
        g.wj(os.path.join(g.DATA, "recipes", f"{name}.json"),
             {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
              "key": {k: {"item": v} for k, v in key.items()},
              "result": {"item": f"{g.MOD}:{name}", "count": count}})
    path = os.path.join(g.ASSETS, "lang", "en_us.json")
    with open(path, encoding="utf-8") as f:
        lang = json.load(f)
    for k, v in NAMES.items():
        lang[f"item.{g.MOD}.{k}"] = v
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(lang, indent=2) + "\n")
    print("ok")


if __name__ == "__main__":
    main()
