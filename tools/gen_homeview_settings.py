#!/usr/bin/env python3
"""Texture and lang keys for the HomeView settings / thermostat panel / rename dialog. Safe to re-run."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_climate as g
from PIL import Image

Image.new("RGBA", (16, 16), (255, 255, 255, 255)).save(os.path.join(g.ASSETS, "textures", "block", "wallpaper_white.png"))
path = os.path.join(g.ASSETS, "lang", "en_us.json")
lang = g.json.load(open(path, encoding="utf-8"))
h = f"gui.{g.MOD}.home."
lang.update({
    h + "settings": "HomeView settings", h + "time_source": "Time", h + "time_format": "Format",
    h + "time_game": "In-game time", h + "time_server": "Server time",
    h + "format_12": "12 hour", h + "format_24": "24 hour",
    h + "wallpaper": "Wallpaper", h + "done": "Done", h + "save": "Save", h + "cancel": "Cancel",
    h + "default_name": "Default",
    h + "rename": "Rename device", h + "rename_hint": "Up to 16 characters. Blank = default name.",
    h + "room_temp": "Room %s\u00B0C", h + "target": "Target", h + "mode": "Mode",
    h + "thermostat_hint": "Click: temperature and mode. Right-click: on / off",
})
lang.update({
    h + "widgets": "Widgets", h + "clock_widget": "Clock", h + "weather_widget": "Weather",
    h + "day": "Day %s", h + "weather": "Weather", h + "daytime": "Daytime", h + "nighttime": "Night",
    h + "weather_clear": "Clear", h + "weather_rain": "Rain", h + "weather_thunder": "Thunderstorm", h + "weather_none": "No weather",
    h + "press": "Press", h + "playing": "Playing", h + "paused": "Paused", h + "volume": "Vol %s",
    h + "no_media": "Nothing playing",
})
lang.update({
    h + "move_end": "Move to end",
    h + "edit_pick": "Click a tile to move it, or use Hide / Show",
    h + "edit_drop": "Click another tile to swap places",
})
lang.update({
    h + "tab_devices": "Devices", h + "tab_groups": "Groups", h + "new_group": "New group", h + "back": "Back",
    h + "group_open": "Lights (%s)", h + "delete": "Delete",
    h + "member_0": "Add", h + "member_1": "In group", h + "member_2": "Move here",
    h + "click_rename": "Click to rename", h + "rename_group": "Rename group",
    h + "groups_title": "Light groups", h + "group_lights": "Lights in %s", h + "group_state": "%s lights",
})
for i, n in enumerate(["Midnight", "Ocean", "Sunset", "Forest", "Lavender", "Rose", "Slate", "Dawn"]):
    lang[f"gui.{g.MOD}.wallpaper_{i}"] = n
g.wj(path, lang)
print("ok")
