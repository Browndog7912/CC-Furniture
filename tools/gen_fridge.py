#!/usr/bin/env python3
"""3D models for the two block tall Fridge (reuses the mat_* textures).
Standalone and safe to re-run. Run from the project root:  python3 tools/gen_fridge.py"""
import os
import gen_climate as g

TEX = {"w": "mat_appliance_white", "m": "mat_steel", "k": "mat_black", "c": "mat_charcoal", "g": "mat_led_green"}


# All models face north: the front is at z = 0.
def body(y0):
    el = g.cube((0, y0, 2), (16, 16, 16), "w")
    el["faces"]["north"] = {"texture": "#c"}      # shows as the seal around the doors
    return el


def handle(y0, y1, mounts=("bottom", "top")):
    """A bar handle. The fridge door's one crosses both blocks, so each half has only its outer mount."""
    els = [g.cube((12.5, y0, 0), (13.5, y1, 0.5), "m")]
    if "bottom" in mounts:
        els.append(g.cube((12.5, y0, 0.5), (13.5, y0 + 1, 1), "m"))
    if "top" in mounts:
        els.append(g.cube((12.5, y1 - 1, 0.5), (13.5, y1, 1), "m"))
    return els


def lower():
    return [body(1),
            g.cube((1, 0, 3), (15, 1, 15), "c"),                  # plinth
            g.cube((0.25, 1.5, 1), (15.75, 16, 2), "w")           # fridge door
            ] + handle(9, 16, ("bottom",))


def upper():
    return [body(0),
            g.cube((0.25, 0, 1), (15.75, 7.75, 2), "w"),          # fridge door, top part
            g.cube((0.25, 8.25, 1), (15.75, 15.75, 2), "w"),      # freezer door
            g.cube((3, 1.5, 0.75), (8.5, 7, 1), "k"),             # water dispenser
            g.cube((3.5, 1.5, 0.25), (8, 2, 0.75), "m"),          # drip tray
            g.cube((5, 4.5, 0.5), (6.5, 5.5, 0.75), "m"),         # tap
            g.cube((4, 6, 0.5), (5, 6.5, 0.75), "g")              # light
            ] + handle(0, 6, ("top",)) + handle(9.5, 14.5)


def model(elements, extra=None):
    m = {"parent": "minecraft:block/block",
         "textures": dict({k: g.T(v) for k, v in TEX.items()}, particle=g.T("mat_appliance_white")),
         "elements": elements}
    m.update(extra or {})
    return m


def main():
    blocks = os.path.join(g.ASSETS, "models", "block")
    g.wj(os.path.join(blocks, "fridge_lower.json"), model(lower()))
    g.wj(os.path.join(blocks, "fridge_upper.json"), model(upper()))
    whole = lower()
    for el in upper():
        el["from"][1] += 16
        el["to"][1] += 16
        whole.append(el)
    g.wj(os.path.join(g.ASSETS, "models", "item", "fridge.json"), model(whole, {"display": {
        "gui": {"rotation": [30, 225, 0], "translation": [0, -3.25, 0], "scale": [0.46, 0.46, 0.46]},
        "fixed": {"translation": [0, -4, 0], "scale": [0.5, 0.5, 0.5]},
        "ground": {"translation": [0, 1, 0], "scale": [0.2, 0.2, 0.2]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [0.25, 0.25, 0.25]},
        "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, -2, 0], "scale": [0.28, 0.28, 0.28]}}}))
    variants = {}
    for facing, y in g.YROT:
        for half in ("lower", "upper"):
            for tall in (False, True):
                # a not yet grown fridge from an older version keeps the old one block model
                name = "fridge_upper" if half == "upper" else "fridge_lower" if tall else "fridge"
                v = {"model": g.T(name)}
                if y:
                    v["y"] = y
                variants[f"facing={facing},half={half},tall={str(tall).lower()}"] = v
    g.wj(os.path.join(g.ASSETS, "blockstates", "fridge.json"), {"variants": variants})
    g.wj(os.path.join(g.DATA, "loot_tables", "blocks", "fridge.json"), {"type": "minecraft:block", "pools": [{
        "rolls": 1.0, "bonus_rolls": 0.0,
        "entries": [{"type": "minecraft:item", "name": f"{g.MOD}:fridge", "conditions": [{
            "condition": "minecraft:block_state_property", "block": f"{g.MOD}:fridge", "properties": {"half": "lower"}}]}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    print("ok")


if __name__ == "__main__":
    main()
