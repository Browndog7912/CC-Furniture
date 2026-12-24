#!/usr/bin/env python3
"""Models and data for the Water Tap, Water Purifier, Water Cooler, Kettle, Cooking Pot, Frying Pan, Mug and Bowl
(reuses the existing mat_* textures). Standalone and safe to re-run. Run from the project root:
python3 tools/gen_kitchenware.py"""
import os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_climate as g

g.TEXTURES.update({"a": "mat_water", "y": "mat_ceramic", "o": "mat_coffee", "j": "mat_glass", "f": "mat_food",
                   "q": "mat_brass"})
c = g.cube
NAMES = {"water_tap": "Water Tap", "water_purifier": "Water Purifier", "water_cooler": "Water Cooler",
         "kettle": "Kettle", "cooking_pot": "Cooking Pot", "frying_pan": "Frying Pan", "mug": "Mug", "bowl": "Bowl"}
METAL = ("water_tap", "water_purifier", "water_cooler", "kettle", "cooking_pot", "frying_pan")


def tap(on):
    els = [
        c((6, 6, 14.5), (10, 10, 16), "m"),                 # wall flange
        c((7.25, 7.25, 9), (8.75, 8.75, 14.5), "m"),        # pipe
        c((7, 5.5, 7), (9, 8.75, 9), "m"),                  # nozzle
        c((7.4, 5, 7.4), (8.6, 5.5, 8.6), "k"),
        c((7.5, 8.75, 10.75), (8.5, 10.5, 11.75), "m"),     # handle
        c((6, 10.5, 10.25), (10, 11.5, 12.25), "d"),
    ]
    if on:
        els.append(c((7.6, 0, 7.6), (8.4, 5, 8.4), "a"))    # the water stream
    return els


def purifier():
    return [
        c((3, 0, 3), (13, 2, 13), "k"),                     # base
        c((3.5, 2, 3.5), (12.5, 12, 12.5), "w"),            # housing
        c((4.5, 4, 2.9), (11.5, 10, 3.5), "m"),             # window frame
        c((5, 4.5, 2.8), (11, 9.5, 3.4), "j"),              # window
        c((5.5, 5, 3.4), (10.5, 8, 4), "a"),                # water behind it
        c((4, 12, 4), (12, 13, 12), "m"),                   # cap
        c((9.5, 10.5, 2.8), (11, 11.5, 3.5), "g"),          # status light
        c((5, 10.5, 2.8), (8, 11.5, 3.5), "k"),
    ]


def cooler():
    return [
        c((3, 0, 3), (13, 10, 13), "w"),                    # cabinet
        c((4, 3, 2.9), (12, 9, 3.2), "m"),                  # front panel
        c((5.5, 5, 1.8), (7.5, 6.5, 3), "b"),               # cold tap
        c((8.5, 5, 1.8), (10.5, 6.5, 3), "d"),              # hot tap
        c((4, 2.5, 1.5), (12, 3, 3.2), "m"),                # drip tray
        c((4, 10, 4), (12, 14, 12), "j"),                   # reservoir
        c((4.6, 10, 4.6), (11.4, 13, 11.4), "a"),
        c((5.5, 14, 5.5), (10.5, 15, 10.5), "m"),           # cap
    ]


def kettle():
    return [
        c((4, 0, 4), (12, 7, 12), "m"),                     # body
        c((5, 7, 5), (11, 8, 11), "m"),
        c((5.5, 8, 5.5), (10.5, 8.5, 10.5), "k"),           # lid
        c((7, 8.5, 7), (9, 9.5, 9), "k"),                   # knob
        c((7, 5, 2.5), (9, 7, 4), "m"),                     # spout
        c((7.25, 3, 12), (8.75, 8, 13.5), "k"),             # handle
        c((7.25, 8, 9), (8.75, 9, 13.5), "k"),
    ]


def pot(filled):
    els = [
        c((2, 0, 2), (14, 1, 14), "c"),
        c((2, 1, 2), (14, 7, 3), "c"), c((2, 1, 13), (14, 7, 14), "c"),
        c((2, 1, 3), (3, 7, 13), "c"), c((13, 1, 3), (14, 7, 13), "c"),
        c((0.5, 4.5, 6.5), (2, 5.5, 9.5), "k"), c((14, 4.5, 6.5), (15.5, 5.5, 9.5), "k"),
    ]
    if filled:
        els.append(c((3, 1, 3), (13, 5, 13), "a"))
    return els


def pan(food):
    els = [
        c((2, 0, 2), (13, 0.6, 13), "c"),
        c((2, 0.6, 2), (13, 1.8, 3), "c"), c((2, 0.6, 12), (13, 1.8, 13), "c"),
        c((2, 0.6, 3), (3, 1.8, 12), "c"), c((12, 0.6, 3), (13, 1.8, 12), "c"),
        c((6.75, 0.4, 13), (9.25, 1.4, 16), "k"),           # handle
    ]
    if food:
        els.append(c((4.5, 0.6, 4.5), (10.5, 1.4, 10.5), "f"))
    return els


def mug(content):
    els = [
        c((5, 0, 5), (11, 0.8, 11), "y"),
        c((5, 0.8, 5), (11, 5, 5.8), "y"), c((5, 0.8, 10.2), (11, 5, 11), "y"),
        c((5, 0.8, 5.8), (5.8, 5, 10.2), "y"), c((10.2, 0.8, 5.8), (11, 5, 10.2), "y"),
        c((11, 3.4, 7.5), (12.5, 4.2, 8.5), "y"), c((11.7, 1.5, 7.5), (12.5, 4.2, 8.5), "y"),
        c((11, 1.5, 7.5), (12.5, 2.3, 8.5), "y"),           # handle
    ]
    if content == "water":
        els.append(c((5.8, 0.8, 5.8), (10.2, 4, 10.2), "a"))
    elif content == "coffee":
        els.append(c((5.8, 0.8, 5.8), (10.2, 4.2, 10.2), "o"))
    return els


def bowl(full):
    els = [
        c((5, 0, 5), (11, 0.8, 11), "y"),
        c((4, 0.8, 4), (12, 2, 5), "y"), c((4, 0.8, 11), (12, 2, 12), "y"),
        c((4, 0.8, 5), (5, 2, 11), "y"), c((11, 0.8, 5), (12, 2, 11), "y"),
        c((3, 2, 3), (13, 3.5, 4), "y"), c((3, 2, 12), (13, 3.5, 13), "y"),
        c((3, 2, 4), (4, 3.5, 12), "y"), c((12, 2, 4), (13, 3.5, 12), "y"),
    ]
    if full:
        els.append(c((5, 0.8, 5), (11, 2.8, 11), "f"))
    return els


def facing_variants(model_for, **props):
    """Blockstate variants for every facing and every combination of the given properties (alphabetical keys)."""
    import itertools
    names = sorted(list(props) + ["facing"])
    out = {}
    for combo in itertools.product(*[props[n] if n != "facing" else [f for f, _ in g.YROT] for n in names]):
        values = dict(zip(names, combo))
        y = dict(g.YROT)[values["facing"]]
        key = ",".join(f"{n}={values[n]}" for n in names)
        out[key] = {"model": g.T(model_for(values)), "y": y}
    return out


BOOL = ["false", "true"]


def models():
    # (name, [(model suffix, elements)], item elements, dy, dz, scale)
    g.model("water_tap", tap(False)); g.model("water_tap_on", tap(True)); g.item("water_tap", tap(False), 0, -3.5, 1.5)
    g.wj(os.path.join(g.ASSETS, "blockstates", "water_tap.json"), {"variants": facing_variants(
        lambda v: "water_tap_on" if v["on"] == "true" else "water_tap", on=BOOL)})

    g.model("water_purifier", purifier()); g.item("water_purifier", purifier(), 1.5, 0, 1.0)
    g.wj(os.path.join(g.ASSETS, "blockstates", "water_purifier.json"), {"variants": facing_variants(
        lambda v: "water_purifier", active=BOOL)})

    g.model("water_cooler", cooler()); g.item("water_cooler", cooler(), 0.5, 0, 1.0)
    g.wj(os.path.join(g.ASSETS, "blockstates", "water_cooler.json"), {"variants": facing_variants(
        lambda v: "water_cooler")})

    g.model("kettle", kettle()); g.item("kettle", kettle(), 3.25, 0, 1.5)
    g.wj(os.path.join(g.ASSETS, "blockstates", "kettle.json"), {"variants": facing_variants(
        lambda v: "kettle", boiling=BOOL)})

    g.model("cooking_pot", pot(False)); g.model("cooking_pot_filled", pot(True)); g.item("cooking_pot", pot(False), 4.5, 0, 1.3)
    g.wj(os.path.join(g.ASSETS, "blockstates", "cooking_pot.json"), {"variants": facing_variants(
        lambda v: "cooking_pot_filled" if v["filled"] == "true" else "cooking_pot", boiling=BOOL, filled=BOOL)})

    g.model("frying_pan", pan(False)); g.model("frying_pan_food", pan(True)); g.item("frying_pan", pan(False), 7, -1, 1.2)
    g.wj(os.path.join(g.ASSETS, "blockstates", "frying_pan.json"), {"variants": facing_variants(
        lambda v: "frying_pan_food" if v["food"] == "true" else "frying_pan", food=BOOL)})

    for content in ("empty", "water", "coffee"):
        g.model("mug" if content == "empty" else "mug_" + content, mug(content))
    g.item("mug", mug("empty"), 5.5, 0, 2.0)
    g.wj(os.path.join(g.ASSETS, "blockstates", "mug.json"), {"variants": facing_variants(
        lambda v: "mug" if v["content"] == "empty" else "mug_" + v["content"], content=["empty", "water", "coffee"])})

    g.model("bowl", bowl(False)); g.model("bowl_full", bowl(True)); g.item("bowl", bowl(False), 6.25, 0, 1.8)
    g.wj(os.path.join(g.ASSETS, "blockstates", "bowl.json"), {"variants": {
        "full=false": {"model": g.T("bowl")}, "full=true": {"model": g.T("bowl_full")}}})


def data():
    m = "minecraft:"
    recipes = {
        "water_tap": ([" L ", "III"], {"L": "lever", "I": "iron_ingot"}, 1),
        "water_purifier": (["IGI", "ICI", "III"], {"I": "iron_ingot", "G": "glass", "C": "charcoal"}, 1),
        "water_cooler": (["GGG", "ICI", "III"], {"G": "glass", "I": "iron_ingot", "C": "cauldron"}, 1),
        "kettle": (["II ", "I I", "III"], {"I": "iron_ingot"}, 1),
        "cooking_pot": (["I I", "III"], {"I": "iron_ingot"}, 1),
        "frying_pan": ([" II", " II", "S  "], {"I": "iron_ingot", "S": "stick"}, 1),
        "mug": (["C C", "CCC"], {"C": "clay_ball"}, 2),
        "bowl": (["C C", " C "], {"C": "clay_ball"}, 2),
    }
    for name, (pattern, key, count) in recipes.items():
        g.wj(os.path.join(g.DATA, "recipes", name + ".json"), {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
            "key": {k: {"item": m + v} for k, v in key.items()}, "result": {"item": f"{g.MOD}:{name}", "count": count}})
        g.wj(os.path.join(g.DATA, "loot_tables", "blocks", name + ".json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                       "entries": [{"type": "minecraft:item", "name": f"{g.MOD}:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    tag = os.path.join(g.ROOT, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    values = g.json.load(open(tag, encoding="utf-8"))["values"]
    values += [f"{g.MOD}:{n}" for n in METAL if f"{g.MOD}:{n}" not in values]
    g.wj(tag, {"replace": False, "values": values})

    path = os.path.join(g.ASSETS, "lang", "en_us.json")
    lang = g.json.load(open(path, encoding="utf-8"))
    msg = f"message.{g.MOD}."
    lang.update({f"block.{g.MOD}.{n}": title for n, title in NAMES.items()})
    lang.update({
        # tap_on / tap_off / tap_needed are shared with the kitchen sink
        msg + "water_full": "It's full.", msg + "water_not_enough": "Not enough water.",
        msg + "water_not_safe": "That water isn't safe to drink. Boil it or purify it first.",
        msg + "water_needs_purified": "This only takes purified water.",
        msg + "water_status": "Water: %1$s / %2$s mL (%3$s)",
        msg + "water_purified": "safe", msg + "water_dirty": "not purified",
        msg + "water_boiling": " - boiling",
        msg + "purifier_status": "Unpurified: %1$s mL, purified: %2$s mL",
        msg + "pot_servings": " - %1$s serving(s) of %2$s",
        msg + "pot_nothing": "Nothing to serve yet.",
        msg + "pot_cant_add": "It can't take that right now (serve the soup first).",
    })
    g.wj(path, lang)


if __name__ == "__main__":
    models()
    data()
    print("kitchenware assets written")
