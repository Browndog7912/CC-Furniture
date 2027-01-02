#!/usr/bin/env python3
"""GUI backgrounds and text for the machines with a Start button.
Standalone and safe to re-run. Run from the project root:  python3 tools/gen_machine_gui.py   (needs Pillow)"""
import json, os
from PIL import Image, ImageDraw

MOD = "cc_furniture"
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "common", "src", "main", "resources", "assets", MOD)

GRID = [(26 + c * 18, 17 + r * 18) for r in range(3) for c in range(3)]
# keep in step with MachineKind
MACHINES = {
    "blender": [(26, 35), (44, 35), (62, 35), (80, 35)],
    "coffee_maker": [(20, 35), (52, 35), (88, 35)],
    "toaster": [(44, 35), (62, 35)],
    "dishwasher": GRID,
    "washing_machine": GRID,
    "waffle_maker": [(62, 26), (80, 26), (62, 50), (80, 50)],
}


def gui(name, slots):
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, 175, 165], fill=(198, 198, 198, 255), outline=(0, 0, 0, 255))
    d.line([1, 1, 174, 1], fill=(255, 255, 255, 255))
    d.line([1, 1, 1, 164], fill=(255, 255, 255, 255))
    d.line([174, 2, 174, 164], fill=(85, 85, 85, 255))
    d.line([2, 164, 174, 164], fill=(85, 85, 85, 255))
    inventory = [(8 + c * 18, y) for y in (84, 102, 120, 142) for c in range(9)]
    for x, y in slots + inventory:
        d.rectangle([x - 1, y - 1, x + 16, y + 16], fill=(139, 139, 139, 255))
        d.line([x - 1, y - 1, x + 15, y - 1], fill=(55, 55, 55, 255))
        d.line([x - 1, y - 1, x - 1, y + 15], fill=(55, 55, 55, 255))
        d.line([x, y + 16, x + 16, y + 16], fill=(255, 255, 255, 255))
        d.line([x + 16, y, x + 16, y + 16], fill=(255, 255, 255, 255))
    im.save(os.path.join(ASSETS, "textures", "gui", f"machine_{name}.png"))


def lang():
    path = os.path.join(ASSETS, "lang", "en_us.json")
    data = json.load(open(path, encoding="utf-8"))
    g = f"gui.{MOD}.machine."
    data.update({
        f"container.{MOD}.coffee_maker": "Coffee Maker",
        g + "start": "Start", g + "water": "Water %s/%s",
        g + "ready": "Ready", g + "running": "Working...", g + "need_items": "Add items",
        g + "need_water": "Add water", g + "need_beans": "Add beans", g + "cups_full": "Take cups",
        g + "wheat_row": "Wheat", g + "eggs_row": "Eggs",
        g + "water_slot": "Water", g + "beans_slot": "Beans", g + "cups_slot": "Cups",
    })
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(data, indent=2) + "\n")


if __name__ == "__main__":
    for name, slots in MACHINES.items():
        gui(name, slots)
    lang()
    print("machine GUI assets written")
