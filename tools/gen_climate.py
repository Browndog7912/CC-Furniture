#!/usr/bin/env python3
"""Models and data for the Air Conditioner, Heater and Thermostat (reuses the existing mat_* textures).
Standalone and safe to re-run. Run from the project root:  python3 tools/gen_climate.py"""
import copy, json, os

MOD = "cc_furniture"
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "common", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", MOD)
DATA = os.path.join(ROOT, "data", MOD)
FACES = ("north", "east", "south", "west", "up", "down")
YROT = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
NAMES = {"air_conditioner": "Air Conditioner", "heater": "Heater", "thermostat": "Thermostat"}
TEXTURES = {"w": "mat_appliance_white", "m": "mat_steel", "k": "mat_black", "c": "mat_charcoal", "e": "mat_ember",
            "g": "mat_led_green", "r": "mat_led_red", "b": "mat_bottle_blue", "d": "mat_btn_red",
            "x": "mat_reflective_white"}


def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(obj, indent=2) + "\n")


def T(name):
    return f"{MOD}:block/{name}"


def cube(frm, to, tex):
    return {"from": list(frm), "to": list(to), "faces": {f: {"texture": "#" + tex} for f in FACES}}


# All models face north: the wall is at z = 16.
def air_conditioner(on):
    els = [
        cube((0, 8, 10), (16, 15, 16), "w"),              # body
        cube((0.5, 9.5, 9), (15.5, 14.5, 10), "w"),       # front cover
        cube((0.5, 9.25, 9), (15.5, 9.5, 10), "m"),       # trim
        cube((1, 7.5, 10.5), (15, 8, 15), "k"),           # air outlet
        cube((0, 7, 11), (1, 8, 16), "w"),                # end caps
        cube((15, 7, 11), (16, 8, 16), "w"),
        cube((2, 10.25, 8.9), (3, 11, 9), "g" if on else "k"),      # power light
        cube((11, 10.25, 8.9), (14, 11.25, 9), "b" if on else "k"),  # display
    ]
    if on:                                                # louvre swung open
        flap = cube((1, 7, 9), (15, 7.5, 11), "w")
        flap["rotation"] = {"origin": [8, 7.25, 11], "axis": "x", "angle": -22.5}
    else:
        flap = cube((1, 8, 9.75), (15, 9.25, 10.25), "m")
    return els + [flap]


def heater(on):
    els = [
        cube((1, 1, 14), (15, 11, 16), "c" if on else "k"),  # back plate
        cube((1, 10, 12), (15, 11, 14), "m"),             # frame
        cube((1, 1, 12), (15, 2, 14), "m"),
        cube((1, 2, 12), (2, 10, 14), "m"),
        cube((14, 2, 12), (15, 10, 14), "m"),
        cube((2.5, 10.25, 11.75), (3.5, 10.75, 12), "r" if on else "k"),  # power light
    ]
    for i in range(6):                                    # heating bars
        x = 2.75 + i * 1.9
        els.append(cube((x, 2, 12.5), (x + 1, 10, 13.5), "e" if on else "c"))
    return els


def thermostat():
    return [
        cube((3, 3, 14), (13, 13, 16), "w"),
        cube((3.5, 7, 13.85), (12.5, 12.5, 14), "m"),     # bezel
        cube((4, 7.5, 13.75), (12, 12, 13.85), "k"),      # screen (text drawn by ThermostatRenderer)
        cube((10, 4, 13.5), (12, 6, 14), "b"),            # lower (viewer's left)
        cube((10.5, 4.75, 13.4), (11.5, 5.25, 13.5), "x"),
        cube((7, 4, 13.5), (9, 6, 14), "m"),              # mode
        cube((4, 4, 13.5), (6, 6, 14), "d"),              # raise
        cube((4.5, 4.75, 13.4), (5.5, 5.25, 13.5), "x"),
        cube((4.75, 4.5, 13.4), (5.25, 5.5, 13.5), "x"),
    ]


def model(name, elements, display=None):
    used = sorted({f["texture"][1:] for el in elements for f in el["faces"].values()})
    textures = {k: T(TEXTURES[k]) for k in used}
    textures["particle"] = textures[used[-1]]
    m = {"parent": "minecraft:block/block", "textures": textures, "elements": elements}
    if display:
        m["display"] = display
    wj(os.path.join(ASSETS, "models", "block", name + ".json"), m)


def item(name, elements, dy, dz, scale):
    """Inventory model: the same shape moved to the middle of the cube."""
    els = copy.deepcopy(elements)
    for el in els:
        for point in [el["from"], el["to"]] + ([el["rotation"]["origin"]] if "rotation" in el else []):
            point[1] += dy
            point[2] += dz
    model(name + "_item", els, {
        "gui": {"rotation": [20, 200, 0], "scale": [scale] * 3},
        "ground": {"translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
        "fixed": {"scale": [scale] * 3},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.4, 0.4, 0.4]},
        "firstperson_righthand": {"rotation": [0, 160, 0], "scale": [0.5, 0.5, 0.5]}})
    wj(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": T(name + "_item")})


def models():
    for name, build, dy, dz, scale in (("air_conditioner", air_conditioner, -3, -4.5, 0.85),
                                       ("heater", heater, 2, -6, 0.9)):
        model(name, build(False))
        model(name + "_on", build(True))
        item(name, build(False), dy, dz, scale)
        wj(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
            f"facing={f},on={str(on).lower()}": {"model": T(name + ("_on" if on else "")), "y": y}
            for f, y in YROT for on in (False, True)}})
    model("thermostat", thermostat())
    item("thermostat", thermostat(), 0, -6.75, 1.25)
    wj(os.path.join(ASSETS, "blockstates", "thermostat.json"), {"variants": {
        f"facing={f}": {"model": T("thermostat"), "y": y} for f, y in YROT}})


def data():
    m = "minecraft:"
    recipes = {
        "air_conditioner": (["III", "IPI", " R "], {"I": "iron_ingot", "P": "packed_ice", "R": "redstone"}),
        "heater": (["III", "IFI", " R "], {"I": "iron_ingot", "F": "furnace", "R": "redstone"}),
        "thermostat": ([" G ", "ICI", " R "], {"G": "glass_pane", "I": "iron_ingot", "C": "clock", "R": "redstone"}),
    }
    for name, (pattern, key) in recipes.items():
        wj(os.path.join(DATA, "recipes", name + ".json"), {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
            "key": {k: {"item": m + v} for k, v in key.items()}, "result": {"item": f"{MOD}:{name}"}})
        wj(os.path.join(DATA, "loot_tables", "blocks", name + ".json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1.0, "bonus_rolls": 0.0,
                       "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    tag = os.path.join(ROOT, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    values = json.load(open(tag, encoding="utf-8"))["values"]
    values += [f"{MOD}:{n}" for n in NAMES if f"{MOD}:{n}" not in values]
    wj(tag, {"replace": False, "values": values})
    path = os.path.join(ASSETS, "lang", "en_us.json")
    lang = json.load(open(path, encoding="utf-8"))
    lang.update({f"block.{MOD}.{n}": title for n, title in NAMES.items()})
    msg = f"message.{MOD}."
    lang.update({
        msg + "climate_selected": "Thermostat selected. Sneak + right-click an air conditioner or heater.",
        msg + "climate_select_first": "Sneak + right-click a thermostat first.",
        msg + "climate_linked": "Linked to the thermostat.",
        msg + "climate_unlinked": "Unlinked.",
        msg + "climate_too_far": "Too far from the thermostat (%1$s blocks max).",
        msg + "climate_too_many": "That thermostat already has %2$s units.",
        msg + "climate_use_thermostat": "Controlled by its thermostat.",
        msg + "thermostat_status": "Room %s°C, set to %s°C, %s, %s unit(s)",
        f"container.{MOD}.thermostat": "Thermostat",
        f"gui.{MOD}.thermostat.off": "Off", f"gui.{MOD}.thermostat.cool": "Cool",
        f"gui.{MOD}.thermostat.heat": "Heat", f"gui.{MOD}.thermostat.auto": "Auto",
        f"gui.{MOD}.thermostat.set": "Set %s\u00b0C", f"gui.{MOD}.thermostat.units": "%s linked unit(s)",
        msg + "thermostat_mode_off": "off", msg + "thermostat_mode_cool": "cooling",
        msg + "thermostat_mode_heat": "heating", msg + "thermostat_mode_auto": "auto",
    })
    wj(path, lang)


if __name__ == "__main__":
    models()
    data()
    print("climate assets written")
