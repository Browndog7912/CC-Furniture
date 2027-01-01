#!/usr/bin/env python3
"""The mod's advancements and their text. Standalone and safe to re-run.
Run from the project root:  python3 tools/gen_achievements.py"""
import glob, json, os
import gen_climate as g

M = g.MOD


def ids(*names):
    return [f"{M}:{n}" for n in names]


def has(*names):
    """Holding any one of these."""
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": ids(*names)}]}}


def eats(name):
    return {"trigger": "minecraft:consume_item", "conditions": {"item": {"items": ids(name)}}}


CODE = {"trigger": "minecraft:impossible"}   # granted by util/Achievements.java
KITCHEN = ("fridge", "stove", "oven", "dishwasher", "kitchen_sink", "microwave", "coffee_maker", "toaster")


def all_items():
    return sorted(os.path.basename(p)[:-5] for p in glob.glob(os.path.join(g.ASSETS, "models", "item", "*.json"))
                  if registered(os.path.basename(p)[:-5]))


def registered(name):
    src = os.path.join(g.ROOT, "..", "java", "com", "ccfurniture")
    for f in ("block/ModBlocks.java", "item/ModItems.java"):
        with open(os.path.join(src, f), encoding="utf-8") as fh:
            text = fh.read()
        if f'("{name}"' in text or f'id("{name}")' in text or f'food("{name}"' in text:
            return True
    return False


# name: (parent, icon, frame, title, description, criteria)
def table():
    return {
        "root": (None, "fridge", "task", "CC: Furniture", "Get your first piece of furniture",
                 {"done": has(*all_items())}),
        "cool_storage": ("root", "fridge", "task", "Chill Out", "Get a Fridge", {"done": has("fridge")}),
        "home_chef": ("root", "stove", "task", "Home Chef", "Get a Stove, Oven or Grill",
                      {"done": has("stove", "oven", "grill")}),
        "dream_kitchen": ("cool_storage", "kitchen_sink", "challenge", "Dream Kitchen",
                          "Get a Fridge, Stove, Oven, Dishwasher, Sink, Microwave, Coffee Maker and Toaster",
                          {n: has(n) for n in KITCHEN}),
        "good_morning": ("home_chef", "coffee", "task", "Good Morning", "Drink a coffee", {"done": eats("coffee")}),
        "toast": ("home_chef", "toast", "task", "Pop!", "Eat a slice of toast", {"done": eats("toast")}),
        "waffle": ("home_chef", "waffle", "task", "Waffle On", "Eat a waffle", {"done": eats("waffle")}),
        "smoothie": ("home_chef", "smoothie", "task", "Smooth Operator", "Drink a smoothie", {"done": eats("smoothie")}),
        "bright_idea": ("smart_living", "smart_ceiling_light", "task", "Bright Idea", "Get a Smart Light",
                        {"done": has("smart_ceiling_light", "smart_wall_light")}),
        "perfect_temperature": ("smart_living", "thermostat", "task", "Just Right", "Get a Thermostat",
                                {"done": has("thermostat")}),
        "channel_surfer": ("root", "smart_tv_remote", "task", "Channel Surfer", "Get a Smart TV Remote",
                           {"done": has("smart_tv_remote")}),
        "open_for_business": ("root", "restaurant_server", "task", "Open for Business", "Get a Restaurant Server",
                              {"done": has("restaurant_server")}),
        "home_brain": ("root", "smarthome_server", "task", "The Brains", "Get a SmartHome Server",
                       {"done": has("smarthome_server")}),
        "smart_living": ("home_brain", "smart_home_link", "goal", "Smart Living", "Link a device to your smart home",
                         {"done": CODE}),
        "home_view": ("smart_living", "home_view_wall", "task", "At a Glance", "Get a HomeView",
                      {"done": has("home_view_wall", "home_view_stand")}),
        "lock_and_key": ("smart_living", "locked_smart_door", "task", "Under Lock and Key", "Get a Locked Smart Door",
                         {"done": has("locked_smart_door")}),
        "double_doors": ("smart_living", "smart_door", "goal", "Grand Entrance",
                         "Link side by side smart doors as one", {"done": CODE}),
        "ding_dong": ("smart_living", "smart_camera_doorbell", "task", "Ding Dong", "Ring a Smart Camera Doorbell",
                      {"done": CODE}),
        "say_cheese": ("smart_living", "smart_camera", "task", "Say Cheese", "Look through a smart camera",
                       {"done": CODE}),
    }


def main():
    lang_path = os.path.join(g.ASSETS, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    for name, (parent, icon, frame, title, desc, criteria) in table().items():
        key = f"advancements.{M}.{name}"
        lang[key + ".title"] = title
        lang[key + ".description"] = desc
        display = {"icon": {"item": f"{M}:{icon}"}, "title": {"translate": key + ".title"},
                   "description": {"translate": key + ".description"}, "frame": frame,
                   "show_toast": parent is not None, "announce_to_chat": parent is not None}
        adv = {"display": display, "criteria": criteria}
        if parent is None:
            display["background"] = f"{M}:textures/block/kitchen_floor.png"
        else:
            adv["parent"] = f"{M}:{parent}"
        g.wj(os.path.join(g.DATA, "advancements", f"{name}.json"), adv)
    with open(lang_path, "w", encoding="utf-8") as f:
        f.write(json.dumps(lang, indent=2) + "\n")
    print("ok", len(table()), "advancements;", len(all_items()), "items count for the first one")


if __name__ == "__main__":
    main()
