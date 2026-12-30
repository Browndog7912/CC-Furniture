package com.ccfurniture.blockentity;

import com.ccfurniture.CCFurniture;
import com.ccfurniture.block.ModBlocks;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModBlockEntities {
	public static final BlockEntityType<StoveBlockEntity> STOVE = register("stove",
		FabricBlockEntityTypeBuilder.create(StoveBlockEntity::new, ModBlocks.STOVE).build());
	public static final BlockEntityType<OvenBlockEntity> OVEN = register("oven",
		FabricBlockEntityTypeBuilder.create(OvenBlockEntity::new, ModBlocks.OVEN).build());
	public static final BlockEntityType<DishwasherBlockEntity> DISHWASHER = register("dishwasher",
		FabricBlockEntityTypeBuilder.create(DishwasherBlockEntity::new, ModBlocks.DISHWASHER).build());
	public static final BlockEntityType<KitchenSinkBlockEntity> KITCHEN_SINK = register("kitchen_sink",
		FabricBlockEntityTypeBuilder.create(KitchenSinkBlockEntity::new, ModBlocks.KITCHEN_SINK).build());
	public static final BlockEntityType<FridgeBlockEntity> FRIDGE = register("fridge",
		FabricBlockEntityTypeBuilder.create(FridgeBlockEntity::new, ModBlocks.FRIDGE).build());

	public static final BlockEntityType<MicrowaveBlockEntity> MICROWAVE = register("microwave",
		FabricBlockEntityTypeBuilder.create(MicrowaveBlockEntity::new, ModBlocks.MICROWAVE).build());
	public static final BlockEntityType<CoffeeMakerBlockEntity> COFFEE_MAKER = register("coffee_maker",
		FabricBlockEntityTypeBuilder.create(CoffeeMakerBlockEntity::new, ModBlocks.COFFEE_MAKER).build());
	public static final BlockEntityType<PlateBlockEntity> PLATE = register("plate",
		FabricBlockEntityTypeBuilder.create(PlateBlockEntity::new, ModBlocks.PLATE).build());

	public static final BlockEntityType<KitchenHoodBlockEntity> KITCHEN_HOOD = register("kitchen_hood",
		FabricBlockEntityTypeBuilder.create(KitchenHoodBlockEntity::new, ModBlocks.KITCHEN_HOOD).build());
	public static final BlockEntityType<ToasterBlockEntity> TOASTER = register("toaster",
		FabricBlockEntityTypeBuilder.create(ToasterBlockEntity::new, ModBlocks.TOASTER).build());

	public static final BlockEntityType<BlenderBlockEntity> BLENDER = register("blender",
		FabricBlockEntityTypeBuilder.create(BlenderBlockEntity::new, ModBlocks.BLENDER).build());
	public static final BlockEntityType<WaffleMakerBlockEntity> WAFFLE_MAKER = register("waffle_maker",
		FabricBlockEntityTypeBuilder.create(WaffleMakerBlockEntity::new, ModBlocks.WAFFLE_MAKER).build());

	public static final BlockEntityType<KitchenCounterBlockEntity> KITCHEN_COUNTER = register("kitchen_counter",
		FabricBlockEntityTypeBuilder.create(KitchenCounterBlockEntity::new, ModBlocks.KITCHEN_COUNTER).build());
	public static final BlockEntityType<KitchenCabinetBlockEntity> KITCHEN_CABINET = register("kitchen_cabinet",
		FabricBlockEntityTypeBuilder.create(KitchenCabinetBlockEntity::new, ModBlocks.KITCHEN_CABINET).build());

	public static final BlockEntityType<GrillBlockEntity> GRILL = register("grill",
		FabricBlockEntityTypeBuilder.create(GrillBlockEntity::new, ModBlocks.GRILL).build());

	public static final BlockEntityType<MailboxBlockEntity> MAILBOX = register("mailbox",
		FabricBlockEntityTypeBuilder.create(MailboxBlockEntity::new, ModBlocks.MAILBOX).build());

	public static final BlockEntityType<CollectionBoxBlockEntity> COLLECTION_BOX = register("collection_box",
		FabricBlockEntityTypeBuilder.create(CollectionBoxBlockEntity::new, ModBlocks.COLLECTION_BOX).build());

	public static final BlockEntityType<FanBlockEntity> FAN = register("fan",
		FabricBlockEntityTypeBuilder.create(FanBlockEntity::new, ModBlocks.FAN).build());
	public static final BlockEntityType<DeskLampBlockEntity> DESK_LAMP = register("desk_lamp",
		FabricBlockEntityTypeBuilder.create(DeskLampBlockEntity::new, ModBlocks.DESK_LAMP).build());

	public static final BlockEntityType<BedsideTableBlockEntity> BEDSIDE_TABLE = register("bedside_table",
		FabricBlockEntityTypeBuilder.create(BedsideTableBlockEntity::new, ModBlocks.BEDSIDE_TABLE).build());

	public static final BlockEntityType<CeilingFanBlockEntity> CEILING_FAN = register("ceiling_fan",
		FabricBlockEntityTypeBuilder.create(CeilingFanBlockEntity::new, ModBlocks.CEILING_FAN).build());

	public static final BlockEntityType<WashingMachineBlockEntity> WASHING_MACHINE = register("washing_machine",
		FabricBlockEntityTypeBuilder.create(WashingMachineBlockEntity::new, ModBlocks.WASHING_MACHINE).build());
	public static final BlockEntityType<DrinkingFountainBlockEntity> DRINKING_FOUNTAIN = register("drinking_fountain",
		FabricBlockEntityTypeBuilder.create(DrinkingFountainBlockEntity::new, ModBlocks.DRINKING_FOUNTAIN).build());

	public static final BlockEntityType<FloorLampBlockEntity> FLOOR_LAMP = register("floor_lamp",
		FabricBlockEntityTypeBuilder.create(FloorLampBlockEntity::new, ModBlocks.FLOOR_LAMP).build());
	public static final BlockEntityType<ToolboxBlockEntity> TOOLBOX = register("toolbox",
		FabricBlockEntityTypeBuilder.create(ToolboxBlockEntity::new, ModBlocks.TOOLBOX).build());
	public static final BlockEntityType<WallShelfBlockEntity> WALL_SHELF = register("wall_shelf",
		FabricBlockEntityTypeBuilder.create(WallShelfBlockEntity::new, ModBlocks.WALL_SHELF).build());
	public static final BlockEntityType<BlindsBlockEntity> BLINDS = register("blinds",
		FabricBlockEntityTypeBuilder.create(BlindsBlockEntity::new, ModBlocks.BLINDS).build());

	public static final BlockEntityType<VendingMachineBlockEntity> VENDING_MACHINE = register("vending_machine",
		FabricBlockEntityTypeBuilder.create(VendingMachineBlockEntity::new, ModBlocks.VENDING_MACHINE).build());

	public static final BlockEntityType<ClimateUnitBlockEntity> CLIMATE_UNIT = register("climate_unit",
		FabricBlockEntityTypeBuilder.create(ClimateUnitBlockEntity::new, ModBlocks.AIR_CONDITIONER, ModBlocks.HEATER).build());
	public static final BlockEntityType<AlarmClockBlockEntity> ALARM_CLOCK = register("alarm_clock",
		FabricBlockEntityTypeBuilder.create(AlarmClockBlockEntity::new, ModBlocks.ALARM_CLOCK).build());
	public static final BlockEntityType<WaterTapBlockEntity> WATER_TAP = register("water_tap",
		FabricBlockEntityTypeBuilder.create(WaterTapBlockEntity::new, ModBlocks.WATER_TAP).build());
	public static final BlockEntityType<WaterPurifierBlockEntity> WATER_PURIFIER = register("water_purifier",
		FabricBlockEntityTypeBuilder.create(WaterPurifierBlockEntity::new, ModBlocks.WATER_PURIFIER).build());
	public static final BlockEntityType<WaterCoolerBlockEntity> WATER_COOLER = register("water_cooler",
		FabricBlockEntityTypeBuilder.create(WaterCoolerBlockEntity::new, ModBlocks.WATER_COOLER).build());
	public static final BlockEntityType<KettleBlockEntity> KETTLE = register("kettle",
		FabricBlockEntityTypeBuilder.create(KettleBlockEntity::new, ModBlocks.KETTLE).build());
	public static final BlockEntityType<CookingPotBlockEntity> COOKING_POT = register("cooking_pot",
		FabricBlockEntityTypeBuilder.create(CookingPotBlockEntity::new, ModBlocks.COOKING_POT).build());
	public static final BlockEntityType<FryingPanBlockEntity> FRYING_PAN = register("frying_pan",
		FabricBlockEntityTypeBuilder.create(FryingPanBlockEntity::new, ModBlocks.FRYING_PAN).build());
	public static final BlockEntityType<MugBlockEntity> MUG = register("mug",
		FabricBlockEntityTypeBuilder.create(MugBlockEntity::new, ModBlocks.MUG).build());
	public static final BlockEntityType<BowlBlockEntity> BOWL = register("bowl",
		FabricBlockEntityTypeBuilder.create(BowlBlockEntity::new, ModBlocks.BOWL).build());
	public static final BlockEntityType<ThermostatBlockEntity> THERMOSTAT = register("thermostat",
		FabricBlockEntityTypeBuilder.create(ThermostatBlockEntity::new, ModBlocks.THERMOSTAT).build());

	public static final BlockEntityType<SmartHomeServerBlockEntity> SMARTHOME_SERVER = register("smarthome_server",
		FabricBlockEntityTypeBuilder.create(SmartHomeServerBlockEntity::new, ModBlocks.SMARTHOME_SERVER).build());
	public static final BlockEntityType<SmartComputerBlockEntity> SMART_COMPUTER = register("smart_computer",
		FabricBlockEntityTypeBuilder.create(SmartComputerBlockEntity::new, ModBlocks.SMART_COMPUTER).build());

	public static final BlockEntityType<HomeViewBlockEntity> HOME_VIEW = register("home_view",
		FabricBlockEntityTypeBuilder.create(HomeViewBlockEntity::new, ModBlocks.HOME_VIEW_WALL, ModBlocks.HOME_VIEW_STAND).build());
	public static final BlockEntityType<RestaurantServerBlockEntity> RESTAURANT_SERVER = register("restaurant_server",
		FabricBlockEntityTypeBuilder.create(RestaurantServerBlockEntity::new, ModBlocks.RESTAURANT_SERVER).build());
	public static final BlockEntityType<KitchenScreenBlockEntity> KITCHEN_SCREEN = register("kitchen_screen",
		FabricBlockEntityTypeBuilder.create(KitchenScreenBlockEntity::new, ModBlocks.KITCHEN_SCREEN).build());
	public static final BlockEntityType<TableScreenBlockEntity> TABLE_SCREEN = register("table_screen",
		FabricBlockEntityTypeBuilder.create(TableScreenBlockEntity::new, ModBlocks.TABLE_SCREEN).build());

	public static final BlockEntityType<LockedDoorBlockEntity> LOCKED_DOOR = register("locked_door",
		FabricBlockEntityTypeBuilder.create(LockedDoorBlockEntity::new, ModBlocks.LOCKED_SMART_DOOR).build());

	private static <T extends BlockEntity> BlockEntityType<T> register(String name, BlockEntityType<T> type) {
		return Registry.register(Registries.BLOCK_ENTITY_TYPE, CCFurniture.id(name), type);
	}

	public static void register() {
		// Touching this class runs the static initializer above.
	}

	private ModBlockEntities() {}
}
