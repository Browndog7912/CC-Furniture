#!/usr/bin/env python3
"""Models and data for the Kitchen Order Screen and the Table Screen (reuses the existing mat_* textures).
Standalone and safe to re-run. Run from the project root: python3 tools/gen_restaurant.py"""
import os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_climate as g

c = g.cube
NAMES = {"restaurant_server": "Restaurant Server", "kitchen_screen": "Kitchen Order Screen", "table_screen": "Table Screen"}


def server():
    # a small tower, front towards -z
    els = [
        c((3, 0, 3), (13, 1, 13), "k"),                    # foot
        c((3, 1, 3), (13, 14, 13), "c"),                   # case
        c((3.5, 1.5, 2.6), (12.5, 13.5, 3), "k"),          # front panel
        c((2.9, 1, 4), (3, 13, 12), "m"),                  # side plates
        c((13, 1, 4), (13.1, 13, 12), "m"),
        c((3, 14, 3), (13, 14.5, 13), "m"),                # top
    ]
    for i in range(4):                                     # drive bays
        els.append(c((4.5, 2 + i * 2.2, 2.4), (9.5, 3.6 + i * 2.2, 2.6), "m"))
        els.append(c((10, 2.5 + i * 2.2, 2.3), (11, 3 + i * 2.2, 2.6), "g" if i % 2 == 0 else "r"))
    for i in range(3):                                     # vents
        els.append(c((4.5, 11 + i * 0.9, 2.5), (11.5, 11.4 + i * 0.9, 2.6), "m"))
    return els


def kitchen_screen():
    # wall at z = 16; the dark screen face is at z = 12.6 (KitchenScreenRenderer draws the text there)
    return [
        c((1, 2, 13), (15, 14, 16), "m"),                  # frame
        c((2, 3, 12.6), (14, 13, 13), "k"),                # screen
        c((11.5, 2.2, 12.7), (13.5, 2.8, 13), "g"),        # status light
        c((2.5, 2.2, 12.7), (4.5, 2.8, 13), "r"),
        c((6, 14, 14), (10, 15, 16), "m"),                 # mount
    ]


def table_screen():
    # the screen's face is at z = 6.5 (TableScreenRenderer draws the text there)
    return [
        c((4, 0, 5), (12, 1, 11), "k"),                    # base
        c((7.5, 1, 7.5), (8.5, 5, 8.5), "m"),              # neck
        c((3, 5, 7), (13, 11.5, 9.5), "m"),                # frame
        c((3.5, 5.5, 6.5), (12.5, 11, 7), "k"),            # screen
        c((11, 4.4, 6.5), (12.5, 5, 7), "g"),              # light
    ]


def models():
    g.model("restaurant_server", server())
    g.item("restaurant_server", server(), 0, 0, 1.0)
    g.wj(os.path.join(g.ASSETS, "blockstates", "restaurant_server.json"), {"variants": {
        f"facing={f}": {"model": g.T("restaurant_server"), "y": y} for f, y in g.YROT}})
    g.model("kitchen_screen", kitchen_screen())
    g.item("kitchen_screen", kitchen_screen(), 0, -6.75, 1.25)
    g.wj(os.path.join(g.ASSETS, "blockstates", "kitchen_screen.json"), {"variants": {
        f"facing={f}": {"model": g.T("kitchen_screen"), "y": y} for f, y in g.YROT}})
    g.model("table_screen", table_screen())
    g.item("table_screen", table_screen(), 0, 0, 1.4)
    g.wj(os.path.join(g.ASSETS, "blockstates", "table_screen.json"), {"variants": {
        f"facing={f}": {"model": g.T("table_screen"), "y": y} for f, y in g.YROT}})


def data():
    m = "minecraft:"
    recipes = {
        "restaurant_server": (["III", "RCR", "III"], {"I": "iron_ingot", "R": "redstone", "C": "comparator"}),
        "kitchen_screen": (["IGI", "IBI", "IRI"], {"I": "iron_ingot", "G": "glass_pane", "B": "bell", "R": "redstone"}),
        "table_screen": (["GGG", "IRI", "III"], {"G": "glass_pane", "I": "iron_ingot", "R": "redstone"}),
    }
    for name, (pattern, key) in recipes.items():
        g.wj(os.path.join(g.DATA, "recipes", name + ".json"), {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
            "key": {k: {"item": m + v} for k, v in key.items()}, "result": {"item": f"{g.MOD}:{name}"}})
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
    lang.update({f"block.{g.MOD}.{n}": title for n, title in NAMES.items()})
    lang.update({
        f"container.{g.MOD}.kitchen_orders": "Kitchen Orders",
        f"container.{g.MOD}.restaurant_server": "Restaurant Server",
        f"container.{g.MOD}.table_screen": "Table Tablet",
        gui + "kitchen.action_0": "Start", gui + "kitchen.action_1": "Ready", gui + "kitchen.action_2": "Serve",
        gui + "kitchen.orders": "Orders: %s", gui + "kitchen.table": "Table %s",
        gui + "kitchen.none": "No orders yet", gui + "kitchen.page": "Page %1$s / %2$s",
        gui + "kitchen.calls": "Calls: %s", gui + "kitchen.clear_calls": "Clear",
        gui + "cat_0": "Entree", gui + "cat_1": "Drinks", gui + "cat_2": "Sides", gui + "cat_3": "Dessert",
        gui + "cat_short_0": "Ent", gui + "cat_short_1": "Drk", gui + "cat_short_2": "Sid", gui + "cat_short_3": "Des",
        gui + "server.remove": "Remove", gui + "server.collect": "Collect", gui + "server.reroll": "New pick",
        gui + "server.currency": "Currency", gui + "server.earnings": "Earnings: %s",
        gui + "server.category": "Type: %s",
        gui + "table.tab_recommended": "Recommended", gui + "table.tab_price": "Price", gui + "table.tab_entree": "Entree",
        gui + "table.tab_drinks": "Drinks", gui + "table.tab_sides": "Sides", gui + "table.tab_dessert": "Dessert",
        gui + "table.tab_basket": "Order List",
        gui + "table.back": "Back", gui + "table.next": "Next", gui + "table.clear": "Clear",
        gui + "table.plates": "Plates", gui + "table.total": "Total",
        gui + "table.pick": "Today's pick", gui + "table.in_season": "In season",
        gui + "table.no_pick": "No menu yet", gui + "table.food_price": "Price:",
        gui + "table.staff": "Staff", gui + "table.help": "Help", gui + "table.watch": "Watch plate",
        gui + "table.checkout": "Checkout",
        gui + "table.order_this": "Order this?", gui + "table.check_out_now": "Check out now?",
        gui + "table.plates_count": "%s plate(s)", gui + "table.yes": "Yes", gui + "table.no": "No",
        gui + "table.not_linked": "This tablet isn't linked to a restaurant.",
        gui + "table.no_dishes": "Nothing here.", gui + "table.basket_empty": "Your order list is empty.",
        gui + "table.order_n": "Order %1$s - %2$s plate(s)",
        gui + "table.status_none": "You have no orders in progress.",
        gui + "table.status_waiting": "Waiting for the kitchen",
        gui + "table.status_cooking": "Being cooked",
        gui + "table.status_ready": "Ready! Staff will bring it.",
        gui + "table.help_1": "Click a food card to order it, then press Yes.",
        gui + "table.help_2": "Right-click a card to take one out of your basket.",
        gui + "table.help_3": "The tabs sort and filter the menu.",
        gui + "table.help_4": "Order List shows your basket. Click a food to remove one.",
        gui + "table.help_5": "Checkout pays and sends your order to the kitchen.",
        gui + "table.help_6": "Watch plate shows how your food is coming along.",
        msg + "kitchen_selected": "Restaurant server selected. Sneak + right-click kitchen screens and table tablets to link them.",
        msg + "kitchen_not_owner": "This restaurant belongs to someone else.",
        msg + "link_select_first": "Use your restaurant server first (right-click it).",
        msg + "link_too_far": "That is too far from the restaurant server (at most %s blocks).",
        msg + "kitchen_linked": "Kitchen screen linked.",
        msg + "kitchen_unlinked": "Kitchen screen unlinked.",
        msg + "kitchen_full": "A restaurant can have up to %s kitchen screens.",
        msg + "kitchen_not_linked": "This kitchen screen isn't linked to a restaurant server yet.",
        msg + "table_linked": "Linked as table %s.",
        msg + "table_unlinked": "Table unlinked.",
        msg + "table_full": "A restaurant can have up to %s tables.",
        msg + "table_not_linked": "This table tablet isn't linked to a restaurant yet.",
        msg + "staff_called": "A member of staff has been called.",
        msg + "staff_wait": "Staff were just called. Please wait a moment.",
        msg + "order_limit": "You can order up to %1$s of a dish and %2$s different dishes at a time.",
        msg + "order_ordered": "Order sent to the kitchen!",
        msg + "order_empty": "Your order is empty.",
        msg + "order_unavailable": "Something on your order isn't available (up to 9 of a dish, %3$s dishes per order).",
        msg + "order_busy": "This table already has %2$s orders in progress.",
        msg + "order_not_enough": "You don't have enough %1$s.",
        msg + "order_not_linked": "This table isn't linked to a restaurant.",
    })
    for stale in ("kitchen.remove", "kitchen.collect", "kitchen.currency", "kitchen.earnings", "table.title",
                  "table.order", "table.status_waiting_old"):
        lang.pop(gui + stale, None)
    for stale in ("table_select_first", "table_too_far"):
        lang.pop(msg + stale, None)
    lang.pop(f"container.{g.MOD}.kitchen_menu", None)
    g.wj(path, lang)


if __name__ == "__main__":
    models()
    data()
    print("restaurant assets written")
