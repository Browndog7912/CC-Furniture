#!/usr/bin/env python3
"""Models, textures, data and text for the hotel system. Standalone and safe to re-run (needs Pillow).
Run from the project root:  python3 tools/gen_hotel.py"""
import glob, json, os
from PIL import Image, ImageDraw
import gen_climate as g
import gen_restaurant as r

M = g.MOD
BLOCKS = {"hotel_server": "Hotel Server", "checkin_kiosk": "Check-in Kiosk",
          "checkin_terminal": "Check-in POS Terminal", "hotel_door": "Hotel Door"}
ITEMS = {"room_card": "Room Card", "wrench": "Wrench"}
WOOD, DARK, TRIM, GOLD = (122, 78, 44), (84, 50, 28), (150, 102, 60), (224, 184, 80)


def png(path, draw):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw(ImageDraw.Draw(im))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)


def door_top(d):
    d.rectangle((0, 0, 15, 15), fill=WOOD, outline=DARK)
    d.rectangle((3, 2, 12, 8), fill=DARK)          # the number plate
    d.rectangle((3, 11, 12, 14), fill=TRIM, outline=DARK)


def door_bottom(d):
    d.rectangle((0, 0, 15, 15), fill=WOOD, outline=DARK)
    d.rectangle((3, 5, 12, 13), fill=TRIM, outline=DARK)
    d.rectangle((11, 0, 14, 4), fill=(40, 44, 52))  # card reader
    d.point((12, 1), fill=(90, 230, 110))
    d.line((11, 3, 13, 3), fill=GOLD)


def card(d):
    d.rectangle((1, 3, 14, 12), fill=(236, 240, 244), outline=(40, 60, 110))
    d.rectangle((2, 5, 13, 6), fill=(40, 44, 52))
    d.rectangle((3, 8, 5, 10), fill=GOLD)
    d.line((7, 9, 12, 9), fill=(70, 100, 170))


def wrench(d):
    d.line((3, 13, 10, 6), fill=(150, 158, 170), width=3)
    d.ellipse((8, 1, 14, 7), fill=(185, 192, 202), outline=(80, 86, 96))
    d.polygon([(11, 4), (15, 0), (13, 0), (10, 3)], fill=(0, 0, 0, 0))
    d.polygon([(11, 4), (15, 0), (15, 2), (12, 5)], fill=(0, 0, 0, 0))


def loot(name, lower_only=False):
    entry = {"type": "minecraft:item", "name": f"{M}:{name}"}
    if lower_only:
        entry["conditions"] = [{"condition": "minecraft:block_state_property", "block": f"{M}:{name}",
                                "properties": {"half": "lower"}}]
    g.wj(os.path.join(g.DATA, "loot_tables", "blocks", name + ".json"), {
        "type": "minecraft:block", "pools": [{"rolls": 1.0, "bonus_rolls": 0.0, "entries": [entry],
                                              "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def facing_block(name, elements, dy, dz, scale):
    g.model(name, elements)
    g.item(name, elements, dy, dz, scale)
    g.wj(os.path.join(g.ASSETS, "blockstates", name + ".json"), {"variants": {
        f"facing={f}": {"model": g.T(name), "y": y} for f, y in g.YROT}})


def retex(elements, old, new):
    for el in elements:
        for face in el["faces"].values():
            if face["texture"] == "#" + old:
                face["texture"] = "#" + new
    return elements


def door():
    """The locked smart door's models and blockstate with wooden textures."""
    blocks = os.path.join(g.ASSETS, "models", "block")
    for path in glob.glob(os.path.join(blocks, "locked_smart_door_*.json")):
        with open(path, encoding="utf-8") as f:
            text = f.read().replace("locked_smart_door", "hotel_door")
        g.wj(path.replace("locked_smart_door", "hotel_door"), json.loads(text))
    with open(os.path.join(g.ASSETS, "blockstates", "locked_smart_door.json"), encoding="utf-8") as f:
        text = f.read().replace("locked_smart_door", "hotel_door")
    g.wj(os.path.join(g.ASSETS, "blockstates", "hotel_door.json"), json.loads(text))
    tex = os.path.join(g.ASSETS, "textures")
    png(os.path.join(tex, "block", "hotel_door_top.png"), door_top)
    png(os.path.join(tex, "block", "hotel_door_bottom.png"), door_bottom)

    def icon(d):
        d.rectangle((4, 0, 11, 15), fill=WOOD, outline=DARK)
        d.rectangle((6, 2, 9, 4), fill=DARK)
        d.point((9, 8), fill=GOLD)
    png(os.path.join(tex, "item", "hotel_door.png"), icon)
    flat_model("hotel_door")


def flat_model(name):
    g.wj(os.path.join(g.ASSETS, "models", "item", name + ".json"),
         {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/{name}"}})


def main():
    facing_block("hotel_server", retex(r.server(), "c", "m"), 0, 0, 1.0)
    facing_block("checkin_kiosk", retex(r.ordering_tablet(), "m", "b"), 0, 0, 1.2)
    facing_block("checkin_terminal", retex(r.pos_terminal(), "m", "b"), 0, 0, 1.2)
    door()
    for name, draw in (("room_card", card), ("wrench", wrench)):
        png(os.path.join(g.ASSETS, "textures", "item", name + ".png"), draw)
        flat_model(name)
    for name in BLOCKS:
        loot(name, name == "hotel_door")

    recipes = {   # pattern, key, how many
        "hotel_server": (["III", "RBR", "III"], {"I": "iron_ingot", "R": "redstone", "B": "red_bed"}, 1),
        "checkin_kiosk": (["GGG", "GBG", " I "], {"G": "glass_pane", "B": "red_bed", "I": "iron_ingot"}, 1),
        "checkin_terminal": ([" G ", "IBI", "ICI"], {"G": "glass_pane", "I": "iron_ingot", "B": "red_bed", "C": "chest"}, 1),
        "hotel_door": (["PP", "PR", "PP"], {"P": "dark_oak_planks", "R": "redstone"}, 3),
        "room_card": (["PPP", "PRP"], {"P": "paper", "R": "redstone"}, 4),
        "wrench": (["I I", " I ", " I "], {"I": "iron_ingot"}, 1),
    }
    for name, (pattern, key, count) in recipes.items():
        g.wj(os.path.join(g.DATA, "recipes", name + ".json"), {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
            "key": {k: {"item": "minecraft:" + v} for k, v in key.items()},
            "result": {"item": f"{M}:{name}", "count": count}})

    tag = os.path.join(g.ROOT, "data", "minecraft", "tags", "blocks", "mineable", "pickaxe.json")
    with open(tag, encoding="utf-8") as f:
        values = json.load(f)["values"]
    values += [f"{M}:{n}" for n in BLOCKS if f"{M}:{n}" not in values]
    g.wj(tag, {"replace": False, "values": values})

    path = os.path.join(g.ASSETS, "lang", "en_us.json")
    with open(path, encoding="utf-8") as f:
        lang = json.load(f)
    msg, gui, box = f"message.{M}.", f"gui.{M}.hotel.", f"container.{M}."
    lang.update({f"block.{M}.{k}": v for k, v in BLOCKS.items()})
    lang.update({f"item.{M}.{k}": v for k, v in ITEMS.items()})
    lang.update({
        f"item.{M}.room_card.room": "Room %s", f"item.{M}.room_card.blank": "Blank. Get one at a check-in desk",
        f"item.{M}.link_tool.hotel": "Hotel server at %s, %s, %s",
        box + "hotel_server": "Hotel Server", box + "checkin_kiosk": "Hotel Check-in",
        box + "checkin_terminal": "Check-in Desk", box + "room_number": "Door Room Number",
        gui + "room": "Room %s", gui + "price": "Per night: %s", gui + "max_nights": "Max nights: %s",
        gui + "rooms": "Rooms taken: %1$s of %2$s",
        gui + "terminal_owner": "POS Terminal: owner only", gui + "terminal_anyone": "POS Terminal: anyone",
        gui + "choose": "Choose a room", gui + "no_rooms": "No rooms available",
        gui + "nights": "Nights", gui + "per_night": "%1$s %2$s per night",
        gui + "check_in": "Check in: %1$s %2$s", gui + "charge": "Charge %1$s %2$s and make card",
        gui + "check_out": "Check out", gui + "new_card": "New card",
        gui + "your_room": "Your room: %s", gui + "time_left": "%s minute(s) left",
        msg + "hotel_selected": "Hotel server selected. Right-click check-in desks and hotel doors to link them.",
        msg + "hotel_select_first": "Right-click your hotel server with the Link Tool first.",
        msg + "hotel_not_owner": "This hotel belongs to someone else.",
        msg + "hotel_not_linked": "This isn't linked to a hotel server yet.",
        msg + "hotel_staff_only": "Staff only.",
        msg + "hotel_linked": "Linked to the hotel.", msg + "hotel_unlinked": "Unlinked from the hotel.",
        msg + "hotel_door_linked": "Door linked as room %s. Use a Wrench to change the number.",
        msg + "hotel_too_far": "That is too far from the hotel server (at most %s blocks).",
        msg + "hotel_booked": "Room %s is yours. Keep your card.",
        msg + "hotel_room_taken": "That room isn't available.",
        msg + "hotel_checked_out": "Checked out of room %s.",
    })
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(lang, indent=2) + "\n")
    print("hotel assets written")


if __name__ == "__main__":
    main()
