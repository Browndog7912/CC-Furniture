#!/usr/bin/env python3
"""Model and data for the Alarm Clock (reuses the existing mat_* textures).
Standalone and safe to re-run. Run from the project root:  python3 tools/gen_clock.py"""
import os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_climate as g

NAME = "alarm_clock"


def alarm_clock():
    c = g.cube
    return [
        c((2, 0, 4.5), (4, 1, 6), "k"), c((12, 0, 4.5), (14, 1, 6), "k"),      # feet
        c((2, 0, 8), (4, 1, 9.5), "k"), c((12, 0, 8), (14, 1, 9.5), "k"),
        c((1, 1, 4), (15, 11, 10), "d"),                                       # red shell
        c((0, 4.5, 5.5), (1, 7.5, 8.5), "m"), c((15, 4.5, 5.5), (16, 7.5, 8.5), "m"),  # side knobs
        c((1.5, 2, 3.9), (14.5, 9, 4), "m"),                                   # bezel
        c((2, 2.5, 3.8), (14, 8.5, 3.9), "k"),                                 # screen (text drawn by AlarmClockRenderer)
        c((2.5, 9.6, 3.85), (4, 10.2, 3.95), "g"),                             # little light
        c((2.5, 11, 5.5), (6.5, 12, 8.5), "m"), c((3, 12, 6), (6, 12.75, 8), "m"),     # left bell
        c((9.5, 11, 5.5), (13.5, 12, 8.5), "m"), c((10, 12, 6), (13, 12.75, 8), "m"),  # right bell
        c((7.5, 11, 6.5), (8.5, 12.5, 7.5), "k"), c((6.75, 12.5, 6), (9.25, 13, 8), "m"),  # hammer
    ]


def main():
    g.model(NAME, alarm_clock())
    g.item(NAME, alarm_clock(), 1.0, 1.1, 1.0)
    g.wj(os.path.join(g.ASSETS, "blockstates", NAME + ".json"), {"variants": {
        f"facing={f}": {"model": g.T(NAME), "y": y} for f, y in g.YROT}})

    g.wj(os.path.join(g.DATA, "recipes", NAME + ".json"), {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["I I", "RCR", "III"],
        "key": {"I": {"item": "minecraft:iron_ingot"}, "R": {"item": "minecraft:redstone"},
                "C": {"item": "minecraft:clock"}}, "result": {"item": f"{g.MOD}:{NAME}"}})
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
        f"block.{g.MOD}.{NAME}": "Alarm Clock",
        f"container.{g.MOD}.{NAME}": "Alarm Clock",
        f"container.{g.MOD}.kitchen_hood": "Kitchen Hood",
        f"gui.{g.MOD}.{NAME}.source": "Show time from",
        f"gui.{g.MOD}.{NAME}.game_time": "In-game time",
        f"gui.{g.MOD}.{NAME}.server_time": "Server time",
        f"gui.{g.MOD}.{NAME}.format": "Format",
        f"gui.{g.MOD}.{NAME}.hour_12": "12-hour",
        f"gui.{g.MOD}.{NAME}.hour_24": "24-hour",
    })
    g.wj(path, lang)
    print("alarm clock assets written")


if __name__ == "__main__":
    main()
