#!/usr/bin/env python3
"""Models, textures and data for the Smart Ceiling Light and Smart Wall Light (16 colours, 4 brightness levels).
Standalone and safe to re-run. Run from the project root: python3 tools/gen_smartlights.py"""
import os, sys, itertools

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_climate as g
from PIL import Image

c = g.cube
NAMES = {"smart_ceiling_light": "Smart Ceiling Light", "smart_wall_light": "Smart Wall Light"}
COLORS = {"white": 0xF9FFFE, "orange": 0xF9801D, "magenta": 0xC74EBD, "light_blue": 0x3AB3DA, "yellow": 0xFED83D,
          "lime": 0x80C71F, "pink": 0xF38BAA, "gray": 0x474F52, "light_gray": 0x9D9D97, "cyan": 0x169C9C,
          "purple": 0x8932B8, "blue": 0x3C44AA, "brown": 0x835432, "green": 0x5E7C16, "red": 0xB02E26, "black": 0x1D1D21}
g.TEXTURES["L"] = "mat_light_white"


def lens_texture(name, rgb):
    r, gg, b = (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255
    img = Image.new("RGBA", (16, 16))
    for yy in range(16):
        for xx in range(16):
            d = max(abs(xx - 7.5), abs(yy - 7.5)) / 7.5          # 0 centre .. 1 edge
            k = 1.0 - 0.28 * d * d
            img.putpixel((xx, yy), (min(255, int(r * k + 40 * (1 - d))), min(255, int(gg * k + 40 * (1 - d))),
                                    min(255, int(b * k + 40 * (1 - d))), 255))
    path = os.path.join(g.ASSETS, "textures", "block", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def ceiling():
    return [
        c((4, 15, 4), (12, 16, 12), "m"),                  # mount plate
        c((3, 14, 3), (13, 15, 13), "w"),                  # housing
        c((3.5, 13.6, 3.5), (12.5, 14, 12.5), "L"),        # lens
    ]


def wall():
    # wall at z = 16
    return [
        c((4, 4, 15), (12, 12, 16), "m"),                  # plate
        c((4.5, 4.5, 12.5), (11.5, 11.5, 15), "w"),        # housing
        c((5, 5, 12), (11, 11, 12.5), "L"),                # lens
    ]


def models():
    lens_texture("mat_light_off", 0xC8C8CE)
    for name, rgb in COLORS.items():
        lens_texture("mat_light_" + name, rgb)
    for shape, build in (("smart_ceiling_light", ceiling), ("smart_wall_light", wall)):
        g.TEXTURES["L"] = "mat_light_off"
        g.model(shape + "_off", build())
        for name in COLORS:
            g.TEXTURES["L"] = "mat_light_" + name
            g.model(f"{shape}_{name}", build())
        g.TEXTURES["L"] = "mat_light_white"
        if shape == "smart_ceiling_light":
            g.item(shape, build(), -8, 0, 1.4)
        else:
            g.item(shape, build(), 0, -6, 1.6)
        variants = {}
        for bright, color, (facing, y), on in itertools.product(range(1, 5), COLORS, g.YROT, ("false", "true")):
            key = f"brightness={bright},color={color},facing={facing},on={on}"
            model = f"{shape}_{color}" if on == "true" else f"{shape}_off"
            variants[key] = {"model": g.T(model), "y": 0 if shape == "smart_ceiling_light" else y}
        g.wj(os.path.join(g.ASSETS, "blockstates", shape + ".json"), {"variants": variants})


def data():
    m = "minecraft:"
    recipes = {
        "smart_ceiling_light": (["IRI", "GDG"], {"I": "iron_ingot", "R": "redstone", "G": "glass_pane", "D": "glowstone"}, 1),
        "smart_wall_light": ([" R ", "IDG"], {"I": "iron_ingot", "R": "redstone", "G": "glass_pane", "D": "glowstone"}, 1),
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
    values += [f"{g.MOD}:{n}" for n in NAMES if f"{g.MOD}:{n}" not in values]
    g.wj(tag, {"replace": False, "values": values})

    path = os.path.join(g.ASSETS, "lang", "en_us.json")
    lang = g.json.load(open(path, encoding="utf-8"))
    lang.update({f"block.{g.MOD}.{n}": t for n, t in NAMES.items()})
    lang.update({
        f"gui.{g.MOD}.device_ceiling_light": "Smart Ceiling Light",
        f"gui.{g.MOD}.device_wall_light": "Smart Wall Light",
        f"gui.{g.MOD}.home.brightness": "Bright %s",
        f"gui.{g.MOD}.home.light_hint": "Smart light: right-click for brightness, shift-click for color",
        f"message.{g.MOD}.light_color": "Color: %s",
        f"message.{g.MOD}.light_brightness": "Brightness: %1$s/%2$s",
    })
    g.wj(path, lang)


if __name__ == "__main__":
    models()
    data()
    print("smart light assets written")
