#!/usr/bin/env python3
"""Models, texture and data for the smart home: SmartHome Server, HomeView (wall and stand), Smart Home Link.
Standalone and safe to re-run. Run from the project root: python3 tools/gen_smarthome.py"""
import os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_climate as g
from PIL import Image, ImageDraw

c = g.cube
NAMES = {"smarthome_server": "SmartHome Server", "home_view_wall": "HomeView (Wall)",
         "home_view_stand": "HomeView (Stand)"}
DEVICES = {"desk_lamp": "Desk Lamp", "floor_lamp": "Floor Lamp", "fan": "Fan", "ceiling_fan": "Ceiling Fan",
           "blinds": "Blinds", "air_conditioner": "Air Conditioner", "heater": "Heater", "thermostat": "Thermostat",
           "dishwasher": "Dishwasher", "washing_machine": "Washing Machine", "microwave": "Microwave",
           "coffee_maker": "Coffee Maker", "toaster": "Toaster", "blender": "Blender", "waffle_maker": "Waffle Maker"}
ROOMS = ["No room", "Living Room", "Kitchen", "Bedroom", "Bathroom", "Office", "Garage", "Outside"]


def server():
    return [
        c((3, 0, 3), (13, 10, 13), "w"),                   # body
        c((3.5, 10, 3.5), (12.5, 10.6, 12.5), "m"),        # cap
        c((4, 1.5, 2.8), (12, 3.5, 3), "k"),               # ports
        c((4, 5, 2.8), (12, 6, 3), "b"),                   # status strip
        c((4, 7, 2.8), (7, 8.5, 3), "k"),
        c((9, 7, 2.8), (10, 8, 3), "g"),
        c((11, 10.6, 11), (11.8, 15, 11.8), "k"),          # antenna
        c((4.5, 10.6, 4.5), (9, 10.9, 5.5), "k"),          # vent
    ]


def view_wall():
    # wall at z = 16; the screen face is at z = 14.4 (HomeViewRenderer draws the time there)
    return [
        c((1, 3, 14.6), (15, 13, 16), "c"),                # frame
        c((2, 4, 14.4), (14, 12, 14.6), "k"),              # screen
        c((7, 3.3, 14.35), (9, 3.7, 14.6), "b"),           # light
    ]


def view_stand():
    # the screen face is at z = 6.9
    return [
        c((3.5, 0, 4.5), (12.5, 3, 11.5), "c"),            # speaker base
        c((7, 3, 7.5), (9, 5, 9.5), "k"),                  # neck
        c((2, 5, 7), (14, 13, 9.5), "c"),                  # frame
        c((2.5, 5.5, 6.9), (13.5, 12.5, 7), "k"),          # screen
        c((6.5, 5.1, 6.85), (9.5, 5.4, 7.05), "b"),        # light
        c((4.5, 3.05, 4.4), (11.5, 3.4, 4.6), "k"),        # base trim
    ]


def link_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((4, 1, 11, 14), 2, fill=(232, 236, 242, 255), outline=(60, 70, 85, 255))
    d.rectangle((6, 3, 9, 6), fill=(26, 29, 36, 255))          # display
    d.point((7, 4), fill=(110, 200, 255, 255)); d.point((8, 5), fill=(110, 200, 255, 255))
    d.rectangle((6, 8, 9, 9), fill=(70, 130, 220, 255))         # link button
    d.point((6, 11), fill=(190, 60, 50, 255)); d.point((9, 11), fill=(60, 170, 90, 255))
    d.point((7, 12), fill=(120, 130, 145, 255)); d.point((8, 12), fill=(120, 130, 145, 255))
    path = os.path.join(g.ASSETS, "textures", "item", "smart_home_link.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def models():
    g.model("smarthome_server", server())
    g.item("smarthome_server", server(), 0, 0, 1.2)
    g.model("home_view_wall", view_wall())
    g.item("home_view_wall", view_wall(), 0, -6.75, 1.25)
    g.model("home_view_stand", view_stand())
    g.item("home_view_stand", view_stand(), 0, 0, 1.2)
    for name in NAMES:
        g.wj(os.path.join(g.ASSETS, "blockstates", name + ".json"), {"variants": {
            f"facing={f}": {"model": g.T(name), "y": y} for f, y in g.YROT}})
    g.wj(os.path.join(g.ASSETS, "models", "item", "smart_home_link.json"), {
        "parent": "minecraft:item/generated", "textures": {"layer0": f"{g.MOD}:item/smart_home_link"}})
    link_texture()


def data():
    m = "minecraft:"
    recipes = {
        "smarthome_server": (["IGI", "RDR", "III"], {"I": "iron_ingot", "G": "glass_pane", "R": "redstone", "D": "diamond"}),
        "home_view_wall": (["GGG", "GQG", "IRI"], {"G": "glass_pane", "Q": "quartz", "I": "iron_ingot", "R": "redstone"}),
        "home_view_stand": (["GGG", "GQG", " I "], {"G": "glass_pane", "Q": "quartz", "I": "iron_ingot"}),
        "smart_home_link": ([" E ", "IRI", " I "], {"E": "ender_pearl", "I": "iron_ingot", "R": "redstone"}),
    }
    for name, (pattern, key) in recipes.items():
        g.wj(os.path.join(g.DATA, "recipes", name + ".json"), {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
            "key": {k: {"item": m + v} for k, v in key.items()}, "result": {"item": f"{g.MOD}:{name}"}})
    for name in NAMES:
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
    msg = f"message.{g.MOD}."
    gui = f"gui.{g.MOD}."
    lang.update({f"block.{g.MOD}.{n}": t for n, t in NAMES.items()})
    lang.update({
        f"item.{g.MOD}.smart_home_link": "Smart Home Link",
        f"item.{g.MOD}.smart_home_link.tooltip_none": "Use on a SmartHome Server to select it",
        f"item.{g.MOD}.smart_home_link.tooltip_selected": "Server at %s, %s, %s: use on devices to link them",
        f"container.{g.MOD}.smarthome_server": "SmartHome Server",
        f"container.{g.MOD}.home_view": "HomeView",
        gui + "home.all": "All", gui + "home.title": "Smart Home", gui + "home.title_of": "%s's Home",
        gui + "home.summary": "%1$s on, %2$s devices",
        gui + "home.offline": "This HomeView isn't linked to a server.",
        gui + "home.empty": "No devices yet. Link some with the Smart Home Link.",
        gui + "home.state_on": "On", gui + "home.state_off": "Off",
        gui + "home.state_machine_on": "Running", gui + "home.state_machine_off": "Ready",
        gui + "home.state_blinds_on": "Open", gui + "home.state_blinds_off": "Closed",
        gui + "home.scene_all_off": "All off", gui + "home.scene_morning": "Good morning", gui + "home.scene_night": "Good night",
        gui + "home.run_all_off": "Run: All off", gui + "home.run_morning": "Run: Morning", gui + "home.run_night": "Run: Night",
        gui + "home.view_only": "View only: the owner turned guest access off",
        gui + "home.unlink": "Unlink", gui + "home.toggle": "%1$s: %2$s",
        gui + "home.guests": "Guests", gui + "home.morning": "Morning", gui + "home.night": "Night",
        gui + "home.on": "On", gui + "home.off": "Off", gui + "home.devices": "Devices: %s",
        msg + "home_not_owner": "This smart home belongs to someone else.",
        msg + "home_selected": "SmartHome Server selected. Use the link on devices and HomeViews to link them.",
        msg + "home_select_first": "Use the Smart Home Link on your SmartHome Server first.",
        msg + "home_link_cleared": "Server forgotten.",
        msg + "home_linked": "%s linked.", msg + "home_unlinked": "%s unlinked.",
        msg + "home_too_far": "That is too far from the server (at most %s blocks).",
        msg + "home_too_many": "A server can control up to %s devices.",
        msg + "home_gone": "That device isn't there any more.",
        msg + "home_view_linked": "HomeView linked.", msg + "home_view_unlinked": "HomeView unlinked.",
        msg + "home_view_not_linked": "This HomeView isn't linked to a server yet.",
        msg + "home_no_access": "The owner only lets themselves control the home.",
        msg + "home_use_thermostat": "That unit is controlled by its thermostat.",
        msg + "home_cant_start": "It couldn't start. Check it has what it needs.",
    })
    lang.update({gui + "device_" + k: v for k, v in DEVICES.items()})
    lang.update({gui + f"room_{i}": n for i, n in enumerate(ROOMS)})
    g.wj(path, lang)


if __name__ == "__main__":
    models()
    data()
    print("smart home assets written")
