#!/usr/bin/env python3
"""Icons, recipes and text for the Link Tool, Door Key and Keycard.
Standalone and safe to re-run (needs Pillow). Run from the project root:  python3 tools/gen_access.py"""
import json, os
from PIL import Image, ImageDraw
import gen_climate as g

DARK = (30, 32, 40, 255)


def icon(name, paint):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(ImageDraw.Draw(im))
    im.save(os.path.join(g.ASSETS, "textures", "item", f"{name}.png"))
    g.wj(os.path.join(g.ASSETS, "models", "item", f"{name}.json"),
         {"parent": "minecraft:item/generated", "textures": {"layer0": f"{g.MOD}:item/{name}"}})


def link_tool(d):      # a wrench with an orange grip
    d.line((3, 12, 9, 6), fill=DARK, width=4)
    d.line((3, 12, 7, 8), fill=(232, 140, 48, 255), width=2)
    d.line((7, 8, 10, 5), fill=(186, 192, 204, 255), width=2)
    d.ellipse((8, 1, 14, 7), fill=(186, 192, 204, 255), outline=DARK)
    d.line((11, 4, 14, 1), fill=(0, 0, 0, 0), width=2)


def door_key(d):
    gold, shade = (240, 196, 64, 255), (150, 112, 30, 255)
    d.ellipse((1, 1, 8, 8), fill=gold, outline=shade)
    d.rectangle((3, 3, 5, 5), fill=(0, 0, 0, 0), outline=shade)
    d.line((7, 7, 13, 13), fill=gold, width=2)
    d.line((10, 12, 8, 14), fill=shade)
    d.line((13, 14, 11, 15), fill=shade)


def keycard(d):
    d.rectangle((1, 3, 14, 12), fill=(232, 236, 242, 255), outline=DARK)
    d.rectangle((2, 4, 13, 5), fill=(60, 120, 220, 255))
    d.rectangle((3, 7, 5, 9), fill=(240, 196, 64, 255))
    d.line((7, 8, 12, 8), fill=(140, 148, 160, 255))
    d.line((7, 10, 10, 10), fill=(140, 148, 160, 255))


def recipes():
    def put(name, data):
        g.wj(os.path.join(g.DATA, "recipes", f"{name}.json"), data)

    def shaped(name, pattern, key):
        put(name, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                   "key": {k: {"item": v} for k, v in key.items()},
                   "result": {"item": f"{g.MOD}:{name}", "count": 1}})

    shaped("link_tool", ["  I", " R ", "C  "],
           {"I": "minecraft:iron_ingot", "R": "minecraft:redstone", "C": "minecraft:copper_ingot"})
    shaped("door_key", ["G ", " I"], {"G": "minecraft:gold_nugget", "I": "minecraft:iron_ingot"})
    shaped("keycard", ["PRP"], {"P": "minecraft:paper", "R": "minecraft:redstone"})
    for name in ("door_key", "keycard"):     # crafting one alone wipes it
        put(f"{name}_blank", {"type": "minecraft:crafting_shapeless", "category": "misc",
                              "ingredients": [{"item": f"{g.MOD}:{name}"}],
                              "result": {"item": f"{g.MOD}:{name}", "count": 1}})


def lang():
    path = os.path.join(g.ASSETS, "lang", "en_us.json")
    with open(path, encoding="utf-8") as f:
        d = json.load(f)
    item, msg = f"item.{g.MOD}.", f"message.{g.MOD}."
    d.update({
        item + "link_tool": "Link Tool", item + "door_key": "Door Key", item + "keycard": "Keycard",
        item + "link_tool.none": "Right-click a thermostat or restaurant server",
        item + "link_tool.thermostat": "Thermostat at %s, %s, %s",
        item + "link_tool.restaurant": "Restaurant server at %s, %s, %s",
        item + "door_key.blank": "Blank. Use on your Locked Smart Door to cut it",
        item + "door_key.cut": "For the door at %s, %s, %s",
        item + "keycard.blank": "Blank. Use on your Locked Smart Door to add it",
        item + "keycard.number": "Card %s",
        msg + "climate_selected": "Thermostat selected. Right-click air conditioners and heaters with the Link Tool.",
        msg + "climate_select_first": "Right-click a thermostat with the Link Tool first.",
        msg + "kitchen_selected": "Restaurant server selected. Right-click kitchen screens and table tablets to link them.",
        msg + "link_select_first": "Right-click your restaurant server with the Link Tool first.",
        msg + "link_deselected": "Selection cleared.",
        msg + "key_cut": "Key cut for this door.", msg + "key_wrong": "That key doesn't fit.",
        msg + "key_not_yours": "Only the door's owner can do that.",
        msg + "door_now_locked": "Door locked.", msg + "door_now_unlocked": "Door unlocked.",
        msg + "card_added": "Keycard added to this door.", msg + "card_accepted": "Access granted.",
        msg + "card_denied": "Access denied.", msg + "keys_cleared": "All keys and keycards for this door were cancelled."})
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(d, indent=2) + "\n")


if __name__ == "__main__":
    icon("link_tool", link_tool)
    icon("door_key", door_key)
    icon("keycard", keycard)
    recipes()
    lang()
    print("ok")
