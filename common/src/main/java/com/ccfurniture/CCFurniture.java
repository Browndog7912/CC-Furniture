package com.ccfurniture;

import com.ccfurniture.util.Compat;
import com.ccfurniture.platform.Platform;
import com.ccfurniture.block.ModBlocks;
import com.ccfurniture.blockentity.ModBlockEntities;
import com.ccfurniture.item.ModItems;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CCFurniture {
	public static final String MOD_ID = "cc_furniture";
	public static final Logger LOGGER = LoggerFactory.getLogger("CC: Furniture");

	public static Identifier id(String path) {
		return Compat.id(MOD_ID, path);
	}

	public static void loadConfig() {
		CCFurnitureConfig.load();
	}

	public static void registerItems() {
		ModItems.register();
	}

	public static void registerBlocks() {
		ModBlocks.register();
	}

	public static void registerBlockEntities() {
		ModBlockEntities.register();
	}

	public static void registerEntities() {
		com.ccfurniture.entity.ModEntities.register();
	}

	public static void registerMenus() {
		com.ccfurniture.screen.ModScreenHandlers.register();
	}

	public static void registerItemGroup() {
		Registry.register(Registries.ITEM_GROUP, id("main"),
		Platform.itemGroup()
			.icon(() -> new ItemStack(ModBlocks.FRIDGE))
			.displayName(Text.translatable("itemGroup.cc_furniture.main"))
			.entries((ctx, entries) -> {
				entries.add(ModBlocks.STOVE);
				entries.add(ModBlocks.OVEN);
				entries.add(ModBlocks.GRILL);
				entries.add(ModBlocks.DISHWASHER);
				entries.add(ModBlocks.WASHING_MACHINE);
				entries.add(ModBlocks.DRINKING_FOUNTAIN);
				entries.add(ModBlocks.KITCHEN_SINK);
				entries.add(ModBlocks.FRIDGE);
				entries.add(ModBlocks.MICROWAVE);
				entries.add(ModBlocks.COFFEE_MAKER);
				entries.add(ModBlocks.PLATE);
				entries.add(ModBlocks.KITCHEN_HOOD);
				entries.add(ModBlocks.TOASTER);
				entries.add(ModBlocks.KITCHEN_COUNTER);
				entries.add(ModBlocks.KITCHEN_CABINET);
				entries.add(ModBlocks.KITCHEN_FLOOR);
				entries.add(ModBlocks.BEDSIDE_TABLE);
				entries.add(ModBlocks.FAN);
				entries.add(ModBlocks.CEILING_FAN);
				entries.add(ModBlocks.FLOOR_LAMP);
				entries.add(ModBlocks.TOOLBOX);
				entries.add(ModBlocks.WALL_SHELF);
				entries.add(ModBlocks.BLINDS);
				entries.add(ModBlocks.ARMCHAIR);
				entries.add(ModBlocks.BOOTH_SEAT);
				entries.add(ModBlocks.FRONT_DESK);
				entries.add(ModBlocks.SNACK_COUNTER);
				entries.add(ModBlocks.DINING_TABLE);
				entries.add(ModBlocks.COFFEE_TABLE);
				entries.add(ModBlocks.DESK_LAMP);
				entries.add(ModBlocks.MAILBOX);
				entries.add(ModBlocks.COLLECTION_BOX);
				entries.add(ModBlocks.ROAD_BARRIER);
				entries.add(ModBlocks.TRAFFIC_CONE);
				entries.add(ModBlocks.BLENDER);
				entries.add(ModBlocks.WAFFLE_MAKER);
				entries.add(ModBlocks.VENDING_MACHINE);
				entries.add(ModBlocks.AIR_CONDITIONER);
				entries.add(ModBlocks.HEATER);
				entries.add(ModBlocks.THERMOSTAT);
				entries.add(ModBlocks.ALARM_CLOCK);
				entries.add(ModItems.SMART_HOME_LINK);
				entries.add(ModItems.SMART_TV_REMOTE);
				entries.add(ModItems.LINK_TOOL);
				entries.add(ModItems.DOOR_KEY);
				entries.add(ModItems.KEYCARD);
				entries.add(ModBlocks.SMARTHOME_SERVER);
				entries.add(ModBlocks.SMART_CEILING_LIGHT);
				entries.add(ModBlocks.SMART_WALL_LIGHT);
				entries.add(ModItems.LIGHT_CIRCUIT_CONNECTOR);
				entries.add(ModBlocks.SMART_SWITCH);
				entries.add(ModBlocks.SMART_CAMERA);
				entries.add(ModBlocks.SMART_COMPUTER);
				entries.add(ModBlocks.SMART_DOOR);
				entries.add(ModBlocks.LOCKED_SMART_DOOR);
				entries.add(ModBlocks.SMART_DOORBELL);
				entries.add(ModBlocks.SMART_BUTTON);
				entries.add(ModBlocks.MOTION_SENSOR);
				entries.add(ModBlocks.SMART_DIMMER);
				entries.add(ModBlocks.HOME_VIEW_WALL);
				entries.add(ModBlocks.HOME_VIEW_STAND);
				entries.add(ModBlocks.RESTAURANT_SERVER);
				entries.add(ModBlocks.KITCHEN_SCREEN);
				entries.add(ModBlocks.TABLE_SCREEN);
				entries.add(ModBlocks.TABLE_MARKER);
				entries.add(ModBlocks.MENU_BOARD);
				entries.add(ModBlocks.HOTEL_SERVER);
				entries.add(ModBlocks.CHECKIN_KIOSK);
				entries.add(ModBlocks.CHECKIN_TERMINAL);
				entries.add(ModBlocks.HOTEL_DOOR);
				entries.add(ModItems.ROOM_CARD);
				entries.add(ModItems.WRENCH);
				entries.add(ModBlocks.ORDERING_TABLET);
				entries.add(ModBlocks.POS_TERMINAL);
				entries.add(ModBlocks.WATER_TAP);
				entries.add(ModBlocks.WATER_PURIFIER);
				entries.add(ModBlocks.WATER_COOLER);
				entries.add(ModBlocks.KETTLE);
				entries.add(ModBlocks.COOKING_POT);
				entries.add(ModBlocks.FRYING_PAN);
				entries.add(ModBlocks.MUG);
				entries.add(ModBlocks.BOWL);
				entries.add(ModItems.COFFEE);
				entries.add(ModItems.BREAD_SLICE);
				entries.add(ModItems.TOAST);
				entries.add(ModItems.SMOOTHIE);
				entries.add(ModItems.WAFFLE);
				entries.add(ModItems.PIZZA);
				entries.add(ModItems.BURGER);
				entries.add(ModItems.FRIES);
				entries.add(ModItems.CHICKEN_SANDWICH);
				entries.add(ModItems.PANCAKES);
				entries.add(ModItems.POPCORN);
				entries.add(ModItems.ICE_CREAM);
				entries.add(ModItems.PASTA);
				entries.add(ModItems.MEATBALL_PASTA);
				entries.add(ModItems.DONUT);
				entries.add(ModItems.DANGO);
				entries.add(ModItems.BROWNIE);
				entries.add(ModItems.HOT_DOG);
				entries.add(ModItems.TACO);
				entries.add(ModItems.LEMONADE);
				entries.add(ModItems.MILKSHAKE);
				entries.add(ModItems.SODA);
				entries.add(ModItems.REUSABLE_WATER_BOTTLE);
				ItemStack fullBottle = new ItemStack(ModItems.REUSABLE_WATER_BOTTLE);
				com.ccfurniture.item.ReusableWaterBottleItem.setDrinks(fullBottle,
					com.ccfurniture.item.ReusableWaterBottleItem.MAX_DRINKS);
				entries.add(fullBottle);
				entries.add(ModItems.DISPOSABLE_WATER_BOTTLE);
			})
			.build());
	}

	public static void registerNetworking() {
		com.ccfurniture.platform.Net.declareToClient(com.ccfurniture.remote.RemoteNetworking.STATUS);
		com.ccfurniture.platform.Net.declareToClient(com.ccfurniture.smarthome.CameraNetworking.VIEW);
		com.ccfurniture.mail.MailboxNetworking.register();
		com.ccfurniture.smarthome.SmartHomeNetworking.register();
		com.ccfurniture.remote.RemoteNetworking.register();
		com.ccfurniture.util.ButtonNetworking.register();
	}

	public static void registerEvents() {
		com.ccfurniture.door.DoorAccess.register();
		com.ccfurniture.hotel.HotelEvents.register();
		com.ccfurniture.vending.VendingEvents.register();
		com.ccfurniture.climate.ClimateLinking.register();
		com.ccfurniture.restaurant.RestaurantEvents.register();
		com.ccfurniture.smarthome.SmartHomeLinking.register();
		com.ccfurniture.smarthome.LightCircuitLinking.register();
		com.ccfurniture.climate.ClimateCompat.register();
	}

	public static boolean hasComputerCraft() {
		return Platform.isModLoaded("computercraft");
	}
}
