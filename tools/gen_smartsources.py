#!/usr/bin/env python3
"""Models, blockstates, recipes, loot and lang for the Smart Switch, Smart Button, Motion Sensor and Smart Dimmer.
Standalone and safe to re-run. Run from the project root: python3 tools/gen_smartsources.py"""
import os, sys, itertools

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_climate as g

c = g.cube
NAMES = {"smart_switch": "Smart Switch", "smart_button": "Smart Button", "motion_sensor": "Motion Sensor",
         "smart_dimmer": "Smart Dimmer"}


# All models face north: the wall is at z = 16.
def switch(on):
    return [
        c((5, 3, 15), (11, 13, 16), "w"),
        c((6, 4.5, 14.2), (10, 8, 15), "k") if not on else c((6, 8, 14.2), (10, 11.5, 15), "k"),
        c((7.5, 11.8, 14.8), (8.5, 12.6, 15), "g" if on else "r"),
    ]


def button(pressed):
    return [
        c((4.5, 4.5, 15), (11.5, 11.5, 16), "w"),
        c((6, 6, 14.7 if pressed else 14.3), (10, 10, 15), "k"),
        c((7.5, 10.2, 14.9), (8.5, 11, 15), "g" if pressed else "r"),
    ]


def motion(active):
    return [
        c((4, 4, 14), (12, 12, 16), "w"),
        c((5, 5, 13), (11, 11, 14), "m"),
        c((6, 6, 11.8), (10, 10, 13), "r" if active else "k"),
        c((7.5, 11.2, 14.5), (8.5, 11.8, 14.6), "g" if active else "k"),
    ]


def dimmer(level):
    y = 4 + level * 1.6
    return [
        c((4, 3, 15), (12, 13, 16), "w"),
        c((7.5, 4, 14.6), (8.5, 12, 15), "k"),
        c((6, y, 14), (10, y + 2, 15), "m"),
    ]


SHAPES = {
    "smart_switch": ("on", [False, True], switch, ["false", "true"], (0, -6, 1.5)),
    "smart_button": ("powered", [False, True], button, ["false", "true"], (0, -6, 1.5)),
    "motion_sensor": ("hold", None, motion, None, (0, -6, 1.4)),
    "smart_dimmer": ("level", [0, 1, 2, 3, 4], dimmer, [str(i) for i in range(5)], (0, -6, 1.5)),
}


def models():
    for name, (prop, values, build, keys, (dy, dz, scale)) in SHAPES.items():
        variants = {}
        if name == "motion_sensor":
            g.model(name + "_idle", build(False))
            g.model(name + "_active", build(True))
            g.item(name, build(False), dy, dz, scale)
            for f, y in g.YROT:
                for hold in range(11):
                    variants[f"facing={f},hold={hold}"] = {"model": g.T(name + ("_active" if hold > 0 else "_idle")), "y": y}
        else:
            for i, v in enumerate(values):
                g.model(f"{name}_{keys[i]}", build(v))
            g.item(name, build(values[0]), dy, dz, scale)
            for f, y in g.YROT:
                for i, k in enumerate(keys):
                    variants[f"facing={f},{prop}={k}"] = {"model": g.T(f"{name}_{k}"), "y": y}
        g.wj(os.path.join(g.ASSETS, "blockstates", name + ".json"), {"variants": variants})


def data():
    m = "minecraft:"
    base = {"I": "iron_ingot", "R": "redstone"}
    recipes = {
        "smart_switch": ([" L ", "IRI"], {**base, "L": "lever"}),
        "smart_button": ([" B ", "IRI"], {**base, "B": "stone_button"}),
        "motion_sensor": ([" O ", "IQI", " R "], {**base, "O": "observer", "Q": "quartz"}),
        "smart_dimmer": ([" P ", "IRI"], {**base, "P": "repeater"}),
    }
    for name, (pattern, key) in recipes.items():
        g.wj(os.path.join(g.DATA, "recipes", name + ".json"), {
            "type": "minecraft:crafting_shaped", "category": "redstone", "pattern": pattern,
            "key": {k: {"item": m + v} for k, v in key.items()}, "result": {"item": f"{g.MOD}:{name}", "count": 1}})
        g.wj(os.path.join(g.DATA, "loot_tables", "blocks", name + ".json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                       "entries": [{"type": "minecraft:item", "name": f"{g.MOD}:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    tag = os.path.join(g.ROOT, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    values = g.json.load(open(tag, encoding="utf-8"))["values"]
    values += [f"{g.MOD}:{n}" for n in NAMES if f"{g.MOD}:{n}" not in values]
    g.wj(tag, {"replace": False, "values": values})

    path = os.path.join(g.ASSETS, "lang", "en_us.json")
    lang = g.json.load(open(path, encoding="utf-8"))
    lang.update({f"block.{g.MOD}.{n}": t for n, t in NAMES.items()})
    h = f"gui.{g.MOD}.home."
    lang.update({
        f"gui.{g.MOD}.device_smart_switch": "Smart Switch", f"gui.{g.MOD}.device_smart_button": "Smart Button",
        f"gui.{g.MOD}.device_motion_sensor": "Motion Sensor", f"gui.{g.MOD}.device_smart_dimmer": "Smart Dimmer",
        h + "state_motion_on": "Motion", h + "state_motion_off": "Clear",
        h + "state_button_on": "Pressed", h + "state_button_off": "Ready",
        h + "level": "Level %s/4", h + "dimmer_hint": "Right-click: change level",
        f"message.{g.MOD}.dimmer_level": "Dimmer: %1$s/%2$s",
        f"message.{g.MOD}.home_read_only": "That device can't be switched from here.",
        h + "view": "View: %s", h + "tab_widgets": "Widgets", h + "tab_rules": "Rules",
        h + "widgets_title": "Widgets from computers", h + "rules_title": "Rules: what each one controls",
        h + "remove": "Remove", h + "clear": "Clear", h + "target_none": "-> nothing",
        h + "widget_switch": "Switch", h + "widget_button": "Button", h + "widget_slider": "Slider", h + "widget_media": "Media",
    })
    g.wj(path, lang)


if __name__ == "__main__":
    models()
    data()
    print("smart source assets written")
