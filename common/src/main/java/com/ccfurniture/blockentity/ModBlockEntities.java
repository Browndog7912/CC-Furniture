package com.ccfurniture.blockentity;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.CCFurniture;
import com.ccfurniture.block.ModBlocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModBlockEntities {
	public static final BlockEntityType<StoveBlockEntity> STOVE = register("stove",
		Platform.blockEntity(StoveBlockEntity::new, ModBlocks.STOVE));
	public static final BlockEntityType<OvenBlockEntity> OVEN = register("oven",
		Platform.blockEntity(OvenBlockEntity::new, ModBlocks.OVEN));
	public static final BlockEntityType<DishwasherBlockEntity> DISHWASHER = register("dishwasher",
		Platform.blockEntity(DishwasherBlockEntity::new, ModBlocks.DISHWASHER));
	public static final BlockEntityType<KitchenSinkBlockEntity> KITCHEN_SINK = register("kitchen_sink",
		Platform.blockEntity(KitchenSinkBlockEntity::new, ModBlocks.KITCHEN_SINK));
	public static final BlockEntityType<FridgeBlockEntity> FRIDGE = register("fridge",
		Platform.blockEntity(FridgeBlockEntity::new, ModBlocks.FRIDGE));

	public static final BlockEntityType<MicrowaveBlockEntity> MICROWAVE = register("microwave",
		Platform.blockEntity(MicrowaveBlockEntity::new, ModBlocks.MICROWAVE));
	public static final BlockEntityType<CoffeeMakerBlockEntity> COFFEE_MAKER = register("coffee_maker",
		Platform.blockEntity(CoffeeMakerBlockEntity::new, ModBlocks.COFFEE_MAKER));
	public static final BlockEntityType<PlateBlockEntity> PLATE = register("plate",
		Platform.blockEntity(PlateBlockEntity::new, ModBlocks.PLATE));

	public static final BlockEntityType<KitchenHoodBlockEntity> KITCHEN_HOOD = register("kitchen_hood",
		Platform.blockEntity(KitchenHoodBlockEntity::new, ModBlocks.KITCHEN_HOOD));
	public static final BlockEntityType<ToasterBlockEntity> TOASTER = register("toaster",
		Platform.blockEntity(ToasterBlockEntity::new, ModBlocks.TOASTER));

	public static final BlockEntityType<BlenderBlockEntity> BLENDER = register("blender",
		Platform.blockEntity(BlenderBlockEntity::new, ModBlocks.BLENDER));
	public static final BlockEntityType<WaffleMakerBlockEntity> WAFFLE_MAKER = register("waffle_maker",
		Platform.blockEntity(WaffleMakerBlockEntity::new, ModBlocks.WAFFLE_MAKER));

	public static final BlockEntityType<KitchenCounterBlockEntity> KITCHEN_COUNTER = register("kitchen_counter",
		Platform.blockEntity(KitchenCounterBlockEntity::new, ModBlocks.KITCHEN_COUNTER, ModBlocks.SNACK_COUNTER));
	public static final BlockEntityType<KitchenCabinetBlockEntity> KITCHEN_CABINET = register("kitchen_cabinet",
		Platform.blockEntity(KitchenCabinetBlockEntity::new, ModBlocks.KITCHEN_CABINET));

	public static final BlockEntityType<GrillBlockEntity> GRILL = register("grill",
		Platform.blockEntity(GrillBlockEntity::new, ModBlocks.GRILL));

	public static final BlockEntityType<MailboxBlockEntity> MAILBOX = register("mailbox",
		Platform.blockEntity(MailboxBlockEntity::new, ModBlocks.MAILBOX));

	public static final BlockEntityType<CollectionBoxBlockEntity> COLLECTION_BOX = register("collection_box",
		Platform.blockEntity(CollectionBoxBlockEntity::new, ModBlocks.COLLECTION_BOX));

	public static final BlockEntityType<FanBlockEntity> FAN = register("fan",
		Platform.blockEntity(FanBlockEntity::new, ModBlocks.FAN));
	public static final BlockEntityType<DeskLampBlockEntity> DESK_LAMP = register("desk_lamp",
		Platform.blockEntity(DeskLampBlockEntity::new, ModBlocks.DESK_LAMP));

	public static final BlockEntityType<BedsideTableBlockEntity> BEDSIDE_TABLE = register("bedside_table",
		Platform.blockEntity(BedsideTableBlockEntity::new, ModBlocks.BEDSIDE_TABLE));

	public static final BlockEntityType<CeilingFanBlockEntity> CEILING_FAN = register("ceiling_fan",
		Platform.blockEntity(CeilingFanBlockEntity::new, ModBlocks.CEILING_FAN));

	public static final BlockEntityType<WashingMachineBlockEntity> WASHING_MACHINE = register("washing_machine",
		Platform.blockEntity(WashingMachineBlockEntity::new, ModBlocks.WASHING_MACHINE));
	public static final BlockEntityType<DrinkingFountainBlockEntity> DRINKING_FOUNTAIN = register("drinking_fountain",
		Platform.blockEntity(DrinkingFountainBlockEntity::new, ModBlocks.DRINKING_FOUNTAIN));

	public static final BlockEntityType<FloorLampBlockEntity> FLOOR_LAMP = register("floor_lamp",
		Platform.blockEntity(FloorLampBlockEntity::new, ModBlocks.FLOOR_LAMP));
	public static final BlockEntityType<ToolboxBlockEntity> TOOLBOX = register("toolbox",
		Platform.blockEntity(ToolboxBlockEntity::new, ModBlocks.TOOLBOX));
	public static final BlockEntityType<WallShelfBlockEntity> WALL_SHELF = register("wall_shelf",
		Platform.blockEntity(WallShelfBlockEntity::new, ModBlocks.WALL_SHELF));
	public static final BlockEntityType<BlindsBlockEntity> BLINDS = register("blinds",
		Platform.blockEntity(BlindsBlockEntity::new, ModBlocks.BLINDS));

	public static final BlockEntityType<VendingMachineBlockEntity> VENDING_MACHINE = register("vending_machine",
		Platform.blockEntity(VendingMachineBlockEntity::new, ModBlocks.VENDING_MACHINE));

	public static final BlockEntityType<ClimateUnitBlockEntity> CLIMATE_UNIT = register("climate_unit",
		Platform.blockEntity(ClimateUnitBlockEntity::new, ModBlocks.AIR_CONDITIONER, ModBlocks.HEATER));
	public static final BlockEntityType<AlarmClockBlockEntity> ALARM_CLOCK = register("alarm_clock",
		Platform.blockEntity(AlarmClockBlockEntity::new, ModBlocks.ALARM_CLOCK));
	public static final BlockEntityType<WaterTapBlockEntity> WATER_TAP = register("water_tap",
		Platform.blockEntity(WaterTapBlockEntity::new, ModBlocks.WATER_TAP));
	public static final BlockEntityType<WaterPurifierBlockEntity> WATER_PURIFIER = register("water_purifier",
		Platform.blockEntity(WaterPurifierBlockEntity::new, ModBlocks.WATER_PURIFIER));
	public static final BlockEntityType<WaterCoolerBlockEntity> WATER_COOLER = register("water_cooler",
		Platform.blockEntity(WaterCoolerBlockEntity::new, ModBlocks.WATER_COOLER));
	public static final BlockEntityType<KettleBlockEntity> KETTLE = register("kettle",
		Platform.blockEntity(KettleBlockEntity::new, ModBlocks.KETTLE));
	public static final BlockEntityType<CookingPotBlockEntity> COOKING_POT = register("cooking_pot",
		Platform.blockEntity(CookingPotBlockEntity::new, ModBlocks.COOKING_POT));
	public static final BlockEntityType<FryingPanBlockEntity> FRYING_PAN = register("frying_pan",
		Platform.blockEntity(FryingPanBlockEntity::new, ModBlocks.FRYING_PAN));
	public static final BlockEntityType<MugBlockEntity> MUG = register("mug",
		Platform.blockEntity(MugBlockEntity::new, ModBlocks.MUG));
	public static final BlockEntityType<BowlBlockEntity> BOWL = register("bowl",
		Platform.blockEntity(BowlBlockEntity::new, ModBlocks.BOWL));
	public static final BlockEntityType<ThermostatBlockEntity> THERMOSTAT = register("thermostat",
		Platform.blockEntity(ThermostatBlockEntity::new, ModBlocks.THERMOSTAT));

	public static final BlockEntityType<SmartHomeServerBlockEntity> SMARTHOME_SERVER = register("smarthome_server",
		Platform.blockEntity(SmartHomeServerBlockEntity::new, ModBlocks.SMARTHOME_SERVER));
	public static final BlockEntityType<SmartComputerBlockEntity> SMART_COMPUTER = register("smart_computer",
		Platform.blockEntity(SmartComputerBlockEntity::new, ModBlocks.SMART_COMPUTER));

	public static final BlockEntityType<HomeViewBlockEntity> HOME_VIEW = register("home_view",
		Platform.blockEntity(HomeViewBlockEntity::new, ModBlocks.HOME_VIEW_WALL, ModBlocks.HOME_VIEW_STAND));
	public static final BlockEntityType<RestaurantServerBlockEntity> RESTAURANT_SERVER = register("restaurant_server",
		Platform.blockEntity(RestaurantServerBlockEntity::new, ModBlocks.RESTAURANT_SERVER));
	public static final BlockEntityType<KitchenScreenBlockEntity> KITCHEN_SCREEN = register("kitchen_screen",
		Platform.blockEntity(KitchenScreenBlockEntity::new, ModBlocks.KITCHEN_SCREEN));
	public static final BlockEntityType<TableScreenBlockEntity> TABLE_SCREEN = register("table_screen",
		Platform.blockEntity(TableScreenBlockEntity::new, ModBlocks.TABLE_SCREEN, ModBlocks.TABLE_MARKER));
	public static final BlockEntityType<HotelServerBlockEntity> HOTEL_SERVER = register("hotel_server",
		Platform.blockEntity(HotelServerBlockEntity::new, ModBlocks.HOTEL_SERVER));
	public static final BlockEntityType<HotelDeskBlockEntity> HOTEL_DESK = register("hotel_desk",
		Platform.blockEntity(HotelDeskBlockEntity::new, ModBlocks.CHECKIN_KIOSK, ModBlocks.CHECKIN_TERMINAL));
	public static final BlockEntityType<HotelDoorBlockEntity> HOTEL_DOOR = register("hotel_door",
		Platform.blockEntity(HotelDoorBlockEntity::new, ModBlocks.HOTEL_DOOR));
	public static final BlockEntityType<MenuBoardBlockEntity> MENU_BOARD = register("menu_board",
		Platform.blockEntity(MenuBoardBlockEntity::new, ModBlocks.MENU_BOARD));
	public static final BlockEntityType<CounterScreenBlockEntity> COUNTER_SCREEN = register("counter_screen",
		Platform.blockEntity(CounterScreenBlockEntity::new, ModBlocks.ORDERING_TABLET, ModBlocks.POS_TERMINAL));

	public static final BlockEntityType<LockedDoorBlockEntity> LOCKED_DOOR = register("locked_door",
		Platform.blockEntity(LockedDoorBlockEntity::new, ModBlocks.LOCKED_SMART_DOOR));

	private static <T extends BlockEntity> BlockEntityType<T> register(String name, BlockEntityType<T> type) {
		return Registry.register(Registries.BLOCK_ENTITY_TYPE, CCFurniture.id(name), type);
	}

	public static void register() {
		// Touching this class runs the static initializer above.
	}

	private ModBlockEntities() {}
}
