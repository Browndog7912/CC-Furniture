#!/usr/bin/env python3
"""Models, blockstate, recipe, loot, tag and lang for the Smart Camera. Safe to re-run: python3 tools/gen_camera.py"""
import os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_climate as g

c = g.cube
NAME = "smart_camera"


# The model faces north: the wall is at z = 16.
def camera(on):
    return [
        c((5, 5, 15), (11, 11, 16), "w"),
        c((7, 7, 13), (9, 9, 15), "m"),
        c((5, 5.5, 9), (11, 10.5, 13), "w"),
        c((6.5, 6.5, 8), (9.5, 9.5, 9), "k"),
        c((9.6, 9.6, 8.8), (10.4, 10.3, 9), "g" if on else "r"),
    ]


def models():
    variants = {}
    for on in (False, True):
        g.model(f"{NAME}_{'on' if on else 'off'}", camera(on))
    g.item(NAME, camera(True), 0, -4, 1.4)
    for f, y in g.YROT:
        for on in (False, True):
            variants[f"facing={f},on={str(on).lower()}"] = {"model": g.T(f"{NAME}_{'on' if on else 'off'}"), "y": y}
    g.wj(os.path.join(g.ASSETS, "blockstates", NAME + ".json"), {"variants": variants})


def data():
    m = "minecraft:"
    g.wj(os.path.join(g.DATA, "recipes", NAME + ".json"), {
        "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": [" G ", "IOI", " R "],
        "key": {k: {"item": m + v} for k, v in {"G": "glass_pane", "I": "iron_ingot", "O": "observer", "R": "redstone"}.items()},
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
    h = f"gui.{g.MOD}.home."
    cam = f"gui.{g.MOD}.camera."
    lang.update({
        f"block.{g.MOD}.{NAME}": "Smart Camera", f"gui.{g.MOD}.device_{NAME}": "Smart Camera",
        h + "app_cameras": "Cameras", h + "camera_hint": "Click: view. Right-click: on / off",
        cam + "title": "Smart Camera", cam + "live": "LIVE", cam + "no_signal": "No signal - the camera is too far away",
        cam + "off": "Camera is off", cam + "hint": "Drag or arrow keys: look around    A / D: change camera",
        f"message.{g.MOD}.camera_on": "Camera on", f"message.{g.MOD}.camera_off": "Camera off",
        f"message.{g.MOD}.no_cameras": "No cameras are linked to this home",
    })
    g.wj(path, lang)


if __name__ == "__main__":
    models()
    data()
    print("camera assets written")
