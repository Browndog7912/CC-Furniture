package com.ccfurniture.item;

import com.ccfurniture.CCFurniture;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModItems {
	public static final Item COFFEE = Registry.register(Registries.ITEM, CCFurniture.id("coffee"), new CoffeeItem());

	public static final Item BREAD_SLICE = Registry.register(Registries.ITEM, CCFurniture.id("bread_slice"),
		new Item(new Item.Settings().food(new FoodComponent.Builder().hunger(2).saturationModifier(0.4f).build())));
	public static final Item TOAST = Registry.register(Registries.ITEM, CCFurniture.id("toast"),
		new Item(new Item.Settings().food(new FoodComponent.Builder().hunger(4).saturationModifier(0.6f).build())));

	public static final Item SMOOTHIE = Registry.register(Registries.ITEM, CCFurniture.id("smoothie"), new SmoothieItem());
	public static final Item WAFFLE = Registry.register(Registries.ITEM, CCFurniture.id("waffle"),
		new Item(new Item.Settings().food(new FoodComponent.Builder().hunger(5).saturationModifier(0.7f).build())));

	public static final Item PIZZA = food("pizza", 10, 0.7f);
	public static final Item BURGER = food("burger", 10, 0.8f);
	public static final Item FRIES = food("fries", 6, 0.5f);
	public static final Item CHICKEN_SANDWICH = food("chicken_sandwich", 9, 0.7f);


	public static final Item PANCAKES = food("pancakes", 7, 0.6f);
	public static final Item POPCORN = food("popcorn", 3, 0.3f);
	public static final Item ICE_CREAM = food("ice_cream", 4, 0.3f);
	public static final Item PASTA = food("pasta", 7, 0.6f);
	public static final Item MEATBALL_PASTA = food("meatball_pasta", 12, 0.8f);
	public static final Item DONUT = food("donut", 4, 0.3f);
	public static final Item DANGO = food("dango", 5, 0.5f);
	public static final Item BROWNIE = food("brownie", 5, 0.4f);
	public static final Item HOT_DOG = food("hot_dog", 9, 0.7f);
	public static final Item TACO = food("taco", 9, 0.7f);
	public static final Item LEMONADE = drink("lemonade", 3);
	public static final Item MILKSHAKE = drink("milkshake", 5);
	public static final Item SODA = drink("soda", 2);

	private static Item drink(String name, int hunger) {
		return Registry.register(Registries.ITEM, CCFurniture.id(name), new DrinkItem(hunger));
	}

	private static Item food(String name, int hunger, float saturation) {
		return Registry.register(Registries.ITEM, CCFurniture.id(name),
			new Item(new Item.Settings().food(new FoodComponent.Builder().hunger(hunger).saturationModifier(saturation).build())));
	}

	public static final Item REUSABLE_WATER_BOTTLE = Registry.register(Registries.ITEM,
		CCFurniture.id("reusable_water_bottle"), new ReusableWaterBottleItem());
	public static final Item DISPOSABLE_WATER_BOTTLE = Registry.register(Registries.ITEM,
		CCFurniture.id("disposable_water_bottle"), new DisposableWaterBottleItem());

	public static final Item SMART_HOME_LINK = Registry.register(Registries.ITEM, CCFurniture.id("smart_home_link"),
		new SmartHomeLinkItem());

	public static final Item LIGHT_CIRCUIT_CONNECTOR = Registry.register(Registries.ITEM,
		CCFurniture.id("light_circuit_connector"), new LightCircuitConnectorItem());

	public static final Item SMART_TV_REMOTE = Registry.register(Registries.ITEM,
		CCFurniture.id("smart_tv_remote"), new com.ccfurniture.remote.SmartTvRemoteItem());

	public static final Item LINK_TOOL = Registry.register(Registries.ITEM, CCFurniture.id("link_tool"), new LinkToolItem());
	public static final Item ROOM_CARD = Registry.register(Registries.ITEM, CCFurniture.id("room_card"), new RoomCardItem());
	public static final Item WRENCH = Registry.register(Registries.ITEM, CCFurniture.id("wrench"), new WrenchItem());
	public static final Item DOOR_KEY = Registry.register(Registries.ITEM, CCFurniture.id("door_key"), new DoorKeyItem());
	public static final Item KEYCARD = Registry.register(Registries.ITEM, CCFurniture.id("keycard"), new KeycardItem());

	public static void register() {
		// Touching this class runs the static initializer above.
	}

	private ModItems() {}
}
