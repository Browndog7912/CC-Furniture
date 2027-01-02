package com.ccfurniture.block;

import com.ccfurniture.CCFurniture;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.property.Properties;

public final class ModBlocks {
	private static AbstractBlock.Settings metal(MapColor color) {
		return AbstractBlock.Settings.create().mapColor(color).strength(3.0f, 6.0f).sounds(BlockSoundGroup.METAL);
	}

	public static final Block STOVE = register("stove",
		new StoveBlock(metal(MapColor.IRON_GRAY).nonOpaque().luminance(s -> s.get(Properties.LIT) ? 13 : 0)));
	public static final Block OVEN = register("oven",
		new OvenBlock(metal(MapColor.IRON_GRAY).luminance(s -> s.get(Properties.LIT) ? 13 : 0)));
	public static final Block DISHWASHER = register("dishwasher", new DishwasherBlock(metal(MapColor.WHITE_GRAY)));
	public static final Block KITCHEN_SINK = register("kitchen_sink", new KitchenSinkBlock(metal(MapColor.WHITE_GRAY).nonOpaque()));
	public static final Block FRIDGE = register("fridge", new FridgeBlock(metal(MapColor.WHITE).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
	public static final Block MICROWAVE = register("microwave", new MicrowaveBlock(metal(MapColor.IRON_GRAY).strength(2.0f, 4.0f).nonOpaque()));
	public static final Block COFFEE_MAKER = register("coffee_maker", new CoffeeMakerBlock(metal(MapColor.BLACK).strength(2.0f, 4.0f).nonOpaque()));
	public static final Block PLATE = register("plate", new PlateBlock(
		AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(0.5f).sounds(BlockSoundGroup.STONE).nonOpaque()));

	public static final Block KITCHEN_HOOD = register("kitchen_hood",
		new KitchenHoodBlock(metal(MapColor.IRON_GRAY).strength(2.0f, 4.0f).nonOpaque().luminance(s -> 5)));
	public static final Block TOASTER = register("toaster",
		new ToasterBlock(metal(MapColor.IRON_GRAY).strength(1.0f, 3.0f).nonOpaque()));

	public static final Block BLENDER = register("blender",
		new BlenderBlock(metal(MapColor.BLACK).strength(1.0f, 3.0f).nonOpaque()));
	public static final Block WAFFLE_MAKER = register("waffle_maker",
		new WaffleMakerBlock(metal(MapColor.BLACK).strength(1.0f, 3.0f).nonOpaque()));

	public static final Block KITCHEN_COUNTER = register("kitchen_counter",
		new KitchenCounterBlock(metal(MapColor.WHITE_GRAY).strength(2.0f, 4.0f)));
	public static final Block KITCHEN_CABINET = register("kitchen_cabinet",
		new KitchenCabinetBlock(metal(MapColor.WHITE_GRAY).strength(2.0f, 4.0f).nonOpaque()));

	public static final Block GRILL = register("grill",
		new GrillBlock(metal(MapColor.BLACK).strength(2.0f, 4.0f).nonOpaque().luminance(s -> s.get(Properties.LIT) ? 15 : 0)));

	public static final Block MAILBOX = register("mailbox",
		new MailboxBlock(metal(MapColor.BLUE).strength(2.0f, 4.0f).nonOpaque()));

	public static final Block COLLECTION_BOX = register("collection_box",
		new CollectionBoxBlock(metal(MapColor.BLUE).strength(3.0f, 6.0f).nonOpaque()));

	public static final Block FAN = register("fan",
		new FanBlock(metal(MapColor.IRON_GRAY).strength(1.5f, 3.0f).nonOpaque()));
	public static final Block DESK_LAMP = register("desk_lamp",
		new DeskLampBlock(metal(MapColor.GREEN).strength(1.0f, 3.0f).nonOpaque()
			.luminance(s -> s.get(DeskLampBlock.ON) ? 14 : 0)));

	public static final Block KITCHEN_FLOOR = register("kitchen_floor",
		new Block(AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(1.5f, 6.0f).sounds(BlockSoundGroup.STONE)));
	public static final Block BEDSIDE_TABLE = register("bedside_table",
		new BedsideTableBlock(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).strength(1.5f, 3.0f)
			.sounds(BlockSoundGroup.WOOD).nonOpaque()));

	public static final Block CEILING_FAN = register("ceiling_fan",
		new CeilingFanBlock(metal(MapColor.IRON_GRAY).strength(1.5f, 3.0f).nonOpaque()
			.luminance(s -> s.get(CeilingFanBlock.LIT) ? 15 : 0)));
	public static final Block ROAD_BARRIER = register("road_barrier",
		new RoadBarrierBlock(metal(MapColor.ORANGE).strength(2.0f, 4.0f).nonOpaque()));
	public static final Block TRAFFIC_CONE = register("traffic_cone",
		new TrafficConeBlock(AbstractBlock.Settings.create().mapColor(MapColor.ORANGE).strength(0.5f)
			.sounds(BlockSoundGroup.WOOL).nonOpaque()));

	public static final Block WASHING_MACHINE = register("washing_machine",
		new WashingMachineBlock(metal(MapColor.WHITE).nonOpaque()));
	public static final Block DRINKING_FOUNTAIN = register("drinking_fountain",
		new DrinkingFountainBlock(metal(MapColor.IRON_GRAY).strength(2.0f, 4.0f).nonOpaque()));

	public static final Block FLOOR_LAMP = register("floor_lamp",
		new FloorLampBlock(metal(MapColor.BLACK).strength(1.0f, 3.0f).nonOpaque()
			.pistonBehavior(PistonBehavior.DESTROY)
			.luminance(s -> s.get(FloorLampBlock.ON) && s.get(FloorLampBlock.HALF) == DoubleBlockHalf.UPPER ? 15 : 0)));
	public static final Block TOOLBOX = registerToolbox("toolbox",
		new ToolboxBlock(metal(MapColor.RED).strength(2.0f, 4.0f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
	public static final Block WALL_SHELF = register("wall_shelf",
		new WallShelfBlock(AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).strength(1.5f, 3.0f)
			.sounds(BlockSoundGroup.WOOD).nonOpaque()));
	public static final Block BLINDS = register("blinds",
		new BlindsBlock(AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(1.0f, 2.0f)
			.sounds(BlockSoundGroup.BAMBOO_WOOD).nonOpaque()));
	private static AbstractBlock.Settings wooden(MapColor color) {
		return AbstractBlock.Settings.create().mapColor(color).strength(2.0f, 3.0f).sounds(BlockSoundGroup.WOOD).nonOpaque();
	}

	public static final Block BOOTH_SEAT = register("booth_seat", new BoothSeatBlock(wooden(MapColor.RED)));
	public static final Block FRONT_DESK = register("front_desk", new DecorBlock(wooden(MapColor.OAK_TAN), 16));
	public static final Block SNACK_COUNTER = register("snack_counter", new SnackCounterBlock(wooden(MapColor.RED)));
	public static final Block DINING_TABLE = register("dining_table", new DecorBlock(wooden(MapColor.OAK_TAN), 16));
	public static final Block COFFEE_TABLE = register("coffee_table", new DecorBlock(wooden(MapColor.OAK_TAN), 8));

	public static final Block ARMCHAIR = register("armchair",
		new ArmchairBlock(AbstractBlock.Settings.create().mapColor(MapColor.CYAN).strength(1.5f, 3.0f)
			.sounds(BlockSoundGroup.WOOD).nonOpaque()));

	// high blast resistance and immovable, so it can't be blown open or pushed around
	public static final Block VENDING_MACHINE = register("vending_machine",
		new VendingMachineBlock(metal(MapColor.RED).strength(3.0f, 1200.0f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));

	public static final Block AIR_CONDITIONER = register("air_conditioner",
		new AirConditionerBlock(metal(MapColor.WHITE).strength(2.0f, 4.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block HEATER = register("heater",
		new HeaterBlock(metal(MapColor.BLACK).strength(2.0f, 4.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)
			.luminance(s -> s.get(ClimateUnitBlock.ON) ? 8 : 0)));
	public static final Block THERMOSTAT = register("thermostat",
		new ThermostatBlock(metal(MapColor.WHITE).strength(1.0f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));

	public static final Block SMART_CEILING_LIGHT = register("smart_ceiling_light",
		new SmartCeilingLightBlock(metal(MapColor.WHITE).strength(0.5f, 1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)
			.luminance(SmartLightBlock::luminance)));
	public static final Block SMART_WALL_LIGHT = register("smart_wall_light",
		new SmartWallLightBlock(metal(MapColor.WHITE).strength(0.5f, 1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)
			.luminance(SmartLightBlock::luminance)));
	public static final Block SMART_DOOR = registerTall("smart_door",
		new SmartDoorBlock(metal(MapColor.WHITE).strength(3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block LOCKED_SMART_DOOR = registerTall("locked_smart_door",
		new LockedSmartDoorBlock(metal(MapColor.IRON_GRAY).strength(5.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block SMART_DOORBELL = register("smart_camera_doorbell",
		new SmartDoorbellBlock(metal(MapColor.BLACK).strength(0.5f, 1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block SMART_COMPUTER = register("smart_computer",
		new SmartComputerBlock(metal(MapColor.WHITE).strength(1.0f, 3.0f)));
	public static final Block SMART_CAMERA = register("smart_camera",
		new SmartCameraBlock(metal(MapColor.WHITE).strength(0.5f, 1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block SMART_SWITCH = register("smart_switch",
		new SmartSwitchBlock(metal(MapColor.WHITE).strength(0.5f, 1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block SMART_BUTTON = register("smart_button",
		new SmartButtonBlock(metal(MapColor.WHITE).strength(0.5f, 1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block MOTION_SENSOR = register("motion_sensor",
		new MotionSensorBlock(metal(MapColor.WHITE).strength(0.5f, 1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block SMART_DIMMER = register("smart_dimmer",
		new SmartDimmerBlock(metal(MapColor.WHITE).strength(0.5f, 1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block SMARTHOME_SERVER = register("smarthome_server",
		new SmartHomeServerBlock(metal(MapColor.WHITE).strength(3.0f, 1200.0f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
	public static final Block HOME_VIEW_WALL = register("home_view_wall",
		new HomeViewWallBlock(metal(MapColor.BLACK).strength(1.0f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block HOME_VIEW_STAND = register("home_view_stand",
		new HomeViewStandBlock(metal(MapColor.BLACK).strength(1.0f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block RESTAURANT_SERVER = register("restaurant_server",
		new RestaurantServerBlock(metal(MapColor.BLACK).strength(3.0f, 1200.0f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
	public static final Block KITCHEN_SCREEN = register("kitchen_screen",
		new KitchenScreenBlock(metal(MapColor.BLACK).strength(1.5f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block TABLE_SCREEN = register("table_screen",
		new TableScreenBlock(metal(MapColor.BLACK).strength(1.0f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block HOTEL_SERVER = register("hotel_server",
		new HotelServerBlock(metal(MapColor.BLUE).strength(3.0f, 1200.0f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
	public static final Block CHECKIN_KIOSK = register("checkin_kiosk",
		new HotelKioskBlock(metal(MapColor.BLUE).strength(1.0f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
	public static final Block CHECKIN_TERMINAL = register("checkin_terminal",
		new HotelTerminalBlock(metal(MapColor.BLUE).strength(1.5f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
	public static final Block HOTEL_DOOR = registerTall("hotel_door",
		new HotelDoorBlock(metal(MapColor.BROWN).strength(3.0f, 1200.0f).nonOpaque().pistonBehavior(PistonBehavior.BLOCK)));
	public static final Block MENU_BOARD = register("menu_board",
		new MenuBoardBlock(metal(MapColor.BLACK).strength(1.5f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block TABLE_MARKER = register("table_marker",
		new TableMarkerBlock(metal(MapColor.BLACK).strength(1.0f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block ORDERING_TABLET = register("ordering_tablet",
		new OrderingTabletBlock(metal(MapColor.BLACK).strength(1.0f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));
	public static final Block POS_TERMINAL = register("pos_terminal",
		new PosTerminalBlock(metal(MapColor.BLACK).strength(1.5f, 3.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));

	public static final Block ALARM_CLOCK = register("alarm_clock",
		new AlarmClockBlock(metal(MapColor.RED).strength(0.5f, 1.0f).nonOpaque().pistonBehavior(PistonBehavior.DESTROY)));

	public static final Block WATER_TAP = register("water_tap",
		new WaterTapBlock(metal(MapColor.IRON_GRAY).strength(1.5f, 3.0f).nonOpaque()));
	public static final Block WATER_PURIFIER = register("water_purifier",
		new WaterPurifierBlock(metal(MapColor.WHITE).strength(2.0f, 4.0f).nonOpaque()));
	public static final Block WATER_COOLER = register("water_cooler",
		new WaterCoolerBlock(metal(MapColor.WHITE).strength(2.0f, 4.0f).nonOpaque()));
	public static final Block KETTLE = register("kettle",
		new KettleBlock(metal(MapColor.IRON_GRAY).strength(0.8f, 2.0f).nonOpaque()));
	public static final Block COOKING_POT = register("cooking_pot",
		new CookingPotBlock(metal(MapColor.BLACK).strength(1.0f, 2.0f).nonOpaque()));
	public static final Block FRYING_PAN = register("frying_pan",
		new FryingPanBlock(metal(MapColor.BLACK).strength(0.8f, 2.0f).nonOpaque()));
	public static final Block MUG = register("mug", new MugBlock(
		AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(0.3f).sounds(BlockSoundGroup.STONE).nonOpaque()));
	public static final Block BOWL = register("bowl", new BowlBlock(
		AbstractBlock.Settings.create().mapColor(MapColor.WHITE).strength(0.3f).sounds(BlockSoundGroup.STONE).nonOpaque()));

	private static Block registerToolbox(String name, Block block) {
		Registry.register(Registries.ITEM, CCFurniture.id(name), new com.ccfurniture.item.ToolboxItem(block));
		return Registry.register(Registries.BLOCK, CCFurniture.id(name), block);
	}

	/** A two block tall block such as a door. */
	private static Block registerTall(String name, Block block) {
		Registry.register(Registries.ITEM, CCFurniture.id(name), new net.minecraft.item.TallBlockItem(block, new Item.Settings()));
		return Registry.register(Registries.BLOCK, CCFurniture.id(name), block);
	}

	private static Block register(String name, Block block) {
		Registry.register(Registries.ITEM, CCFurniture.id(name), new BlockItem(block, new Item.Settings()));
		return Registry.register(Registries.BLOCK, CCFurniture.id(name), block);
	}

	public static void register() {
		// Touching this class runs the static initializer above.
	}

	private ModBlocks() {}
}
