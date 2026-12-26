package com.ccfurniture.compat;

import com.ccfurniture.blockentity.*;
import dan200.computercraft.api.peripheral.PeripheralLookup;

/** Only loaded when CC: Tweaked is installed (see CCFurniture#onInitialize). */
public final class FurniturePeripherals {
	public static void register() {
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new FurnacePeripheral("stove", (KitchenFurnaceBlockEntity) be), ModBlockEntities.STOVE);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new FurnacePeripheral("oven", (KitchenFurnaceBlockEntity) be), ModBlockEntities.OVEN);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new FurnacePeripheral("grill", (KitchenFurnaceBlockEntity) be), ModBlockEntities.GRILL);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new DishwasherPeripheral((DishwasherBlockEntity) be), ModBlockEntities.DISHWASHER);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new KitchenSinkPeripheral((KitchenSinkBlockEntity) be), ModBlockEntities.KITCHEN_SINK);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new FridgePeripheral((FridgeBlockEntity) be), ModBlockEntities.FRIDGE);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new MicrowavePeripheral((MicrowaveBlockEntity) be), ModBlockEntities.MICROWAVE);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new CoffeeMakerPeripheral((CoffeeMakerBlockEntity) be), ModBlockEntities.COFFEE_MAKER);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new PlatePeripheral((PlateBlockEntity) be), ModBlockEntities.PLATE);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new ToasterPeripheral((ToasterBlockEntity) be), ModBlockEntities.TOASTER);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new StoragePeripheral("kitchen_counter", (SimpleContainerBlockEntity) be), ModBlockEntities.KITCHEN_COUNTER);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new StoragePeripheral("kitchen_cabinet", (SimpleContainerBlockEntity) be), ModBlockEntities.KITCHEN_CABINET);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new MailboxPeripheral((MailboxBlockEntity) be), ModBlockEntities.MAILBOX);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new CollectionBoxPeripheral((CollectionBoxBlockEntity) be), ModBlockEntities.COLLECTION_BOX);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new PowerTogglePeripheral("fan", be, com.ccfurniture.block.FanBlock.ON), ModBlockEntities.FAN);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new PowerTogglePeripheral("desk_lamp", be, com.ccfurniture.block.DeskLampBlock.ON), ModBlockEntities.DESK_LAMP);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new StoragePeripheral("bedside_table", (SimpleContainerBlockEntity) be), ModBlockEntities.BEDSIDE_TABLE);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new BlenderPeripheral((BlenderBlockEntity) be), ModBlockEntities.BLENDER);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new WaffleMakerPeripheral((WaffleMakerBlockEntity) be), ModBlockEntities.WAFFLE_MAKER);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new CeilingFanPeripheral((CeilingFanBlockEntity) be), ModBlockEntities.CEILING_FAN);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new WashingMachinePeripheral((WashingMachineBlockEntity) be), ModBlockEntities.WASHING_MACHINE);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new DrinkingFountainPeripheral((DrinkingFountainBlockEntity) be), ModBlockEntities.DRINKING_FOUNTAIN);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new PowerTogglePeripheral("floor_lamp", be, com.ccfurniture.block.FloorLampBlock.ON), ModBlockEntities.FLOOR_LAMP);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new StoragePeripheral("toolbox", (SimpleContainerBlockEntity) be), ModBlockEntities.TOOLBOX);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new StoragePeripheral("wall_shelf", (SimpleContainerBlockEntity) be), ModBlockEntities.WALL_SHELF);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new BlindsPeripheral((BlindsBlockEntity) be), ModBlockEntities.BLINDS);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new VendingMachinePeripheral((VendingMachineBlockEntity) be), ModBlockEntities.VENDING_MACHINE);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new ThermostatPeripheral((ThermostatBlockEntity) be), ModBlockEntities.THERMOSTAT);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new SmartHomeServerPeripheral((com.ccfurniture.blockentity.SmartHomeServerBlockEntity) be), ModBlockEntities.SMARTHOME_SERVER);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new SmartComputerPeripheral((SmartComputerBlockEntity) be), ModBlockEntities.SMART_COMPUTER);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new RestaurantServerPeripheral((com.ccfurniture.blockentity.RestaurantServerBlockEntity) be), ModBlockEntities.RESTAURANT_SERVER);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new KitchenScreenPeripheral((com.ccfurniture.blockentity.KitchenScreenBlockEntity) be), ModBlockEntities.KITCHEN_SCREEN);
		PeripheralLookup.get().registerForBlockEntity(
			(be, side) -> new TableScreenPeripheral((com.ccfurniture.blockentity.TableScreenBlockEntity) be), ModBlockEntities.TABLE_SCREEN);
	}

	private FurniturePeripherals() {}
}
