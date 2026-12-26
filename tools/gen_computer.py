#!/usr/bin/env python3
"""Textures, model, blockstate, recipe, loot, tag and lang for the Smart Computer Peripheral. Safe to re-run."""
import os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_climate as g
from PIL import Image, ImageDraw

NAME = "smart_computer"


def textures():
    def face(screen):
        img = Image.new("RGBA", (16, 16), (214, 218, 224, 255))
        d = ImageDraw.Draw(img)
        d.rectangle((0, 0, 15, 15), outline=(120, 126, 138, 255))
        if screen:
            d.rectangle((3, 3, 12, 12), fill=(24, 28, 38, 255))
            # a little house: a smart home
            d.polygon([(5, 8), (7, 5), (8, 5), (10, 8)], fill=(245, 215, 122, 255))
            d.rectangle((6, 8, 9, 10), fill=(245, 215, 122, 255))
            d.rectangle((7, 9, 8, 10), fill=(24, 28, 38, 255))
        else:
            for y in (5, 8, 11):
                d.line((4, y, 11, y), fill=(120, 126, 138, 255))
        return img
    out = os.path.join(g.ASSETS, "textures", "block")
    face(True).save(os.path.join(out, NAME + "_side.png"))
    face(False).save(os.path.join(out, NAME + "_end.png"))


def data():
    m = "minecraft:"
    g.wj(os.path.join(g.ASSETS, "models", "block", NAME + ".json"), {
        "parent": "minecraft:block/cube_column",
        "textures": {"side": f"{g.MOD}:block/{NAME}_side", "end": f"{g.MOD}:block/{NAME}_end"}})
    g.wj(os.path.join(g.ASSETS, "models", "item", NAME + ".json"), {"parent": f"{g.MOD}:block/{NAME}"})
    g.wj(os.path.join(g.ASSETS, "blockstates", NAME + ".json"), {"variants": {"": {"model": f"{g.MOD}:block/{NAME}"}}})
    g.wj(os.path.join(g.DATA, "recipes", NAME + ".json"), {
        "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": ["IGI", "RCR", "III"],
        "key": {k: {"item": m + v} for k, v in {"I": "iron_ingot", "G": "glass_pane", "R": "redstone", "C": "comparator"}.items()},
        "result": {"item": f"{g.MOD}:{NAME}", "count": 1}})
    g.wj(os.path.join(g.DATA, "loot_tables", "blocks", NAME + ".json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                   "entries": [{"type": "minecraft:item", "name": f"{g.MOD}:{NAME}"}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    tag = os.path.join(g.ROOT, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    values = g.json.load(open(tag, encoding="utf-8"))["values"]
    if f"{g.MOD}:{NAME}" not in values:
        values.append(f"{g.MOD}:{NAME}")
    g.wj(tag, {"replace": False, "values": values})
    path = os.path.join(g.ASSETS, "lang", "en_us.json")
    lang = g.json.load(open(path, encoding="utf-8"))
    lang.update({
        f"block.{g.MOD}.{NAME}": "Smart Computer Peripheral", f"gui.{g.MOD}.device_{NAME}": "Computer",
        f"gui.{g.MOD}.home.computer_device": "Computer device",
    })
    g.wj(path, lang)


if __name__ == "__main__":
    textures()
    data()
    print("computer peripheral assets written")
