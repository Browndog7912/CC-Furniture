#!/usr/bin/env python3
"""Icon, recipe and text for the Smart TV Remote.
Standalone and safe to re-run (needs Pillow). Run from the project root:  python3 tools/gen_remote.py"""
import json, os
from PIL import Image, ImageDraw
import gen_climate as g


def main():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((4, 0, 11, 15), fill=(52, 56, 68, 255), outline=(20, 22, 28, 255))
    d.point((6, 2), fill=(230, 70, 60, 255))                    # power
    d.point((9, 2), fill=(90, 210, 120, 255))
    for x, y in ((7, 4), (8, 4), (6, 5), (6, 6), (9, 5), (9, 6), (7, 7), (8, 7)):   # d-pad
        d.point((x, y), fill=(196, 202, 214, 255))
    d.rectangle((7, 5, 8, 6), fill=(90, 170, 240, 255))         # click
    for y in (9, 11, 13):
        for x in (6, 9):
            d.point((x, y), fill=(150, 156, 170, 255))
    path = os.path.join(g.ASSETS, "textures", "item", "smart_tv_remote.png")
    im.save(path)
    g.wj(os.path.join(g.ASSETS, "models", "item", "smart_tv_remote.json"),
         {"parent": "minecraft:item/generated", "textures": {"layer0": f"{g.MOD}:item/smart_tv_remote"}})
    g.wj(os.path.join(g.DATA, "recipes", "smart_tv_remote.json"),
         {"type": "minecraft:crafting_shaped", "category": "redstone", "pattern": [" R ", "IBI", "ICI"],
          "key": {"R": {"item": "minecraft:redstone_torch"}, "I": {"item": "minecraft:iron_ingot"},
                  "B": {"item": "minecraft:stone_button"}, "C": {"item": "minecraft:comparator"}},
          "result": {"item": f"{g.MOD}:smart_tv_remote", "count": 1}})
    lang_path = os.path.join(g.ASSETS, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    item = f"item.{g.MOD}.smart_tv_remote"
    msg = f"message.{g.MOD}.remote_"
    gui = f"gui.{g.MOD}.remote."
    lang.update({
        item: "Smart TV Remote",
        item + ".computer": "Computer at %s, %s, %s", item + ".home": "Smart home at %s, %s, %s",
        item + ".unpaired": "Right-click a computer or SmartHome Server to pair",
        item + ".keyboard": "Sneak + right-click: keyboard mode",
        msg + "paired_computer": "Remote paired to the computer", msg + "paired_home": "Remote paired to the smart home",
        msg + "not_allowed": "You can't use that with the remote", msg + "unpaired": "The remote isn't paired",
        msg + "no_signal": "No signal", msg + "computer_off": "The computer is off",
        msg + "computer_ready": "Computer connected", msg + "no_devices": "No devices are linked to this home",
        msg + "device": "%s/%s  %s: %s",
        msg + "keyboard_on": "Keyboard mode on: arrows, Enter, Backspace, Shift, Tab, numpad *",
        msg + "keyboard_off": "Keyboard mode off",
        gui + "up": "\u25b2", gui + "down": "\u25bc", gui + "left": "\u25c0", gui + "right": "\u25b6",
        gui + "click": "OK", gui + "back": "Back", gui + "home": "Home", gui + "pause": "Pause",
        gui + "settings": "* Set", gui + "switch": "Computer / Home"})
    with open(lang_path, "w", encoding="utf-8") as f:
        f.write(json.dumps(lang, indent=2) + "\n")
    print("ok")


if __name__ == "__main__":
    main()
