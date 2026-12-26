#!/usr/bin/env python3
"""Textures, models and data for the Smart Door, Locked Smart Door and Smart Camera Doorbell.
Standalone and safe to re-run (needs Pillow). Run from the project root:  python3 tools/gen_doors.py"""
import json, os
from PIL import Image, ImageDraw
import gen_climate as g

NAMES = {"smart_door": "Smart Door", "locked_smart_door": "Locked Smart Door", "smart_camera_doorbell": "Smart Camera Doorbell"}


def door_textures(name, base, edge, panel, light):
    for half in ("top", "bottom"):
        im = Image.new("RGBA", (16, 16), base)
        d = ImageDraw.Draw(im)
        d.line((0, 0, 0, 15), fill=edge)
        d.line((15, 0, 15, 15), fill=edge)
        d.line((0, 0 if half == "top" else 15, 15, 0 if half == "top" else 15), fill=edge)
        d.rectangle((3, 3, 12, 12), outline=panel)
        if half == "top":
            d.rectangle((5, 5, 10, 9), fill=(70, 110, 140, 255), outline=edge)   # window
            d.point((6, 6), fill=(190, 220, 240, 255))
        else:
            d.rectangle((11, 1, 13, 6), fill=(30, 30, 34, 255))                  # smart lock
            d.point((12, 2), fill=light)
            d.line((11, 8, 13, 8), fill=(200, 200, 205, 255))                    # handle
        path = os.path.join(g.ASSETS, "textures", "block", f"{name}_{half}.png")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        im.save(path)


def doors():
    door_textures("smart_door", (228, 230, 234, 255), (150, 154, 162, 255), (196, 200, 208, 255), (80, 220, 110, 255))
    door_textures("locked_smart_door", (78, 84, 96, 255), (40, 44, 52, 255), (108, 116, 130, 255), (240, 70, 60, 255))
    for name in ("smart_door", "locked_smart_door"):
        for half in ("bottom", "top"):
            for hinge in ("left", "right"):
                for suffix in ("", "_open"):
                    g.wj(os.path.join(g.ASSETS, "models", "block", f"{name}_{half}_{hinge}{suffix}.json"),
                         {"parent": f"minecraft:block/door_{half}_{hinge}{suffix}",
                          "textures": {"bottom": g.T(f"{name}_bottom"), "top": g.T(f"{name}_top")}})
        variants = {}
        for facing, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
            for half, m in (("lower", "bottom"), ("upper", "top")):
                for hinge in ("left", "right"):
                    for opened in (False, True):
                        rot = y
                        if opened:
                            rot = (y + (90 if hinge == "left" else -90)) % 360
                        v = {"model": g.T(f"{name}_{m}_{hinge}{'_open' if opened else ''}")}
                        if rot:
                            v["y"] = rot
                        variants[f"facing={facing},half={half},hinge={hinge},open={str(opened).lower()}"] = v
        g.wj(os.path.join(g.ASSETS, "blockstates", f"{name}.json"), {"variants": variants})
        g.wj(os.path.join(g.ASSETS, "models", "item", f"{name}.json"),
             {"parent": "minecraft:item/generated", "textures": {"layer0": f"{g.MOD}:item/{name}"}})
        icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for i, half in enumerate(("top", "bottom")):
            t = Image.open(os.path.join(g.ASSETS, "textures", "block", f"{name}_{half}.png"))
            icon.paste(t.resize((8, 8), Image.NEAREST), (4, i * 8))
        path = os.path.join(g.ASSETS, "textures", "item", f"{name}.png")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        icon.save(path)


def doorbell():
    name = "smart_camera_doorbell"
    tex = {"k": "mat_black", "c": "mat_charcoal", "m": "mat_steel", "b": "mat_bottle_blue",
           "w": "mat_appliance_white", "g": "mat_led_green"}
    for lit in (False, True):
        els = [
            g.cube((5, 3, 14.5), (11, 13, 16), "c"),          # plate
            g.cube((6, 9.5, 14), (10, 12.5, 14.5), "k"),      # lens housing
            g.cube((7, 10.25, 13.8), (9, 11.75, 14), "b"),    # lens
            g.cube((6.5, 4.5, 14), (9.5, 7.5, 14.5), "g" if lit else "m"),   # button ring
            g.cube((7.25, 5.25, 13.75), (8.75, 6.75, 14), "w"),
        ]
        g.wj(os.path.join(g.ASSETS, "models", "block", f"{name}{'_ringing' if lit else ''}.json"),
             {"parent": "block/block", "textures": dict({k: g.T(v) for k, v in tex.items()}, particle=g.T("mat_charcoal")),
              "elements": els})
    variants = {}
    for facing, y in g.YROT:
        for on in (False, True):
            for lit in (False, True):
                v = {"model": g.T(f"{name}{'_ringing' if lit else ''}")}
                if y:
                    v["y"] = y
                variants[f"facing={facing},on={str(on).lower()},powered={str(lit).lower()}"] = v
    g.wj(os.path.join(g.ASSETS, "blockstates", f"{name}.json"), {"variants": variants})
    g.wj(os.path.join(g.ASSETS, "models", "item", f"{name}.json"), {"parent": g.T(name)})


def data():
    for name in NAMES:
        entry = {"type": "minecraft:item", "name": f"{g.MOD}:{name}"}
        if name.endswith("door"):   # only one half drops the item
            entry["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"{g.MOD}:{name}",
                                    "properties": {"half": "lower"}}]
        g.wj(os.path.join(g.DATA, "loot_tables", "blocks", f"{name}.json"),
             {"type": "minecraft:block", "pools": [{"rolls": 1.0, "bonus_rolls": 0.0, "entries": [entry],
                                                    "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

    def recipe(name, pattern, key):
        g.wj(os.path.join(g.DATA, "recipes", f"{name}.json"),
             {"type": "minecraft:crafting_shaped", "category": "redstone", "pattern": pattern,
              "key": {k: {"item": v} for k, v in key.items()},
              "result": {"item": f"{g.MOD}:{name}", "count": 1}})

    recipe("smart_door", ["PP ", "PPR", "PP "], {"P": "minecraft:quartz", "R": "minecraft:redstone"})
    recipe("locked_smart_door", ["II ", "IIC", "II "], {"I": "minecraft:iron_ingot", "C": "minecraft:comparator"})
    recipe("smart_camera_doorbell", [" G ", "IBI", " R "],
           {"G": "minecraft:glass_pane", "I": "minecraft:iron_ingot", "B": "minecraft:stone_button", "R": "minecraft:redstone"})

    tag = os.path.join(g.ROOT, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    with open(tag, encoding="utf-8") as f:
        t = json.load(f)
    t["values"] += [f"{g.MOD}:{n}" for n in NAMES if f"{g.MOD}:{n}" not in t["values"]]
    g.wj(tag, t)


def lang():
    path = os.path.join(g.ASSETS, "lang", "en_us.json")
    with open(path, encoding="utf-8") as f:
        d = json.load(f)
    for k, v in NAMES.items():
        d[f"block.{g.MOD}.{k}"] = v
    d[f"message.{g.MOD}.door_locked"] = "The door is locked"
    p = f"gui.{g.MOD}."
    d.update({p + "device_smart_door": "Smart Door", p + "device_locked_smart_door": "Locked Door",
              p + "device_doorbell": "Doorbell",
              p + "home.door_open": "Open", p + "home.door_closed": "Closed",
              p + "home.door_locked": "Locked", p + "home.door_unlocked": "Unlocked",
              p + "home.lock_hint": "Click: lock. Right-click: open",
              p + "home.ringing": "Ringing", p + "home.view_camera": "View camera", p + "home.doorbell_idle": "Quiet",
              p + "home.doorbell_banner": "Someone is at the door - click to look"})
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(d, indent=2) + "\n")


if __name__ == "__main__":
    doors()
    doorbell()
    data()
    lang()
    print("ok")
