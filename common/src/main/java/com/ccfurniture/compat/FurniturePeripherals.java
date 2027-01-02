package com.ccfurniture.compat;

import com.ccfurniture.blockentity.*;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.Direction;

import java.util.function.BiFunction;

/** Only loaded when CC: Tweaked is installed. */
public final class FurniturePeripherals {
	/** Implemented by each loader on top of CC: Tweaked's own lookup. */
	public interface Registrar {
		<T extends BlockEntity> void register(BiFunction<T, Direction, IPeripheral> provider, BlockEntityType<T> type);
	}

	public static void register(Registrar registrar) {
		registrar.register(
			(be, side) -> new FurnacePeripheral("stove", (KitchenFurnaceBlockEntity) be), ModBlockEntities.STOVE);
		registrar.register(
			(be, side) -> new FurnacePeripheral("oven", (KitchenFurnaceBlockEntity) be), ModBlockEntities.OVEN);
		registrar.register(
			(be, side) -> new FurnacePeripheral("grill", (KitchenFurnaceBlockEntity) be), ModBlockEntities.GRILL);
		registrar.register(
			(be, side) -> new DishwasherPeripheral((DishwasherBlockEntity) be), ModBlockEntities.DISHWASHER);
		registrar.register(
			(be, side) -> new KitchenSinkPeripheral((KitchenSinkBlockEntity) be), ModBlockEntities.KITCHEN_SINK);
		registrar.register(
			(be, side) -> new FridgePeripheral((FridgeBlockEntity) be), ModBlockEntities.FRIDGE);
		registrar.register(
			(be, side) -> new MicrowavePeripheral((MicrowaveBlockEntity) be), ModBlockEntities.MICROWAVE);
		registrar.register(
			(be, side) -> new CoffeeMakerPeripheral((CoffeeMakerBlockEntity) be), ModBlockEntities.COFFEE_MAKER);
		registrar.register(
			(be, side) -> new PlatePeripheral((PlateBlockEntity) be), ModBlockEntities.PLATE);
		registrar.register(
			(be, side) -> new ToasterPeripheral((ToasterBlockEntity) be), ModBlockEntities.TOASTER);
		registrar.register(
			(be, side) -> new StoragePeripheral("kitchen_counter", (SimpleContainerBlockEntity) be), ModBlockEntities.KITCHEN_COUNTER);
		registrar.register(
			(be, side) -> new StoragePeripheral("kitchen_cabinet", (SimpleContainerBlockEntity) be), ModBlockEntities.KITCHEN_CABINET);
		registrar.register(
			(be, side) -> new MailboxPeripheral((MailboxBlockEntity) be), ModBlockEntities.MAILBOX);
		registrar.register(
			(be, side) -> new CollectionBoxPeripheral((CollectionBoxBlockEntity) be), ModBlockEntities.COLLECTION_BOX);
		registrar.register(
			(be, side) -> new PowerTogglePeripheral("fan", be, com.ccfurniture.block.FanBlock.ON), ModBlockEntities.FAN);
		registrar.register(
			(be, side) -> new PowerTogglePeripheral("desk_lamp", be, com.ccfurniture.block.DeskLampBlock.ON), ModBlockEntities.DESK_LAMP);
		registrar.register(
			(be, side) -> new StoragePeripheral("bedside_table", (SimpleContainerBlockEntity) be), ModBlockEntities.BEDSIDE_TABLE);
		registrar.register(
			(be, side) -> new BlenderPeripheral((BlenderBlockEntity) be), ModBlockEntities.BLENDER);
		registrar.register(
			(be, side) -> new WaffleMakerPeripheral((WaffleMakerBlockEntity) be), ModBlockEntities.WAFFLE_MAKER);
		registrar.register(
			(be, side) -> new CeilingFanPeripheral((CeilingFanBlockEntity) be), ModBlockEntities.CEILING_FAN);
		registrar.register(
			(be, side) -> new WashingMachinePeripheral((WashingMachineBlockEntity) be), ModBlockEntities.WASHING_MACHINE);
		registrar.register(
			(be, side) -> new DrinkingFountainPeripheral((DrinkingFountainBlockEntity) be), ModBlockEntities.DRINKING_FOUNTAIN);
		registrar.register(
			(be, side) -> new PowerTogglePeripheral("floor_lamp", be, com.ccfurniture.block.FloorLampBlock.ON), ModBlockEntities.FLOOR_LAMP);
		registrar.register(
			(be, side) -> new StoragePeripheral("toolbox", (SimpleContainerBlockEntity) be), ModBlockEntities.TOOLBOX);
		registrar.register(
			(be, side) -> new StoragePeripheral("wall_shelf", (SimpleContainerBlockEntity) be), ModBlockEntities.WALL_SHELF);
		registrar.register(
			(be, side) -> new BlindsPeripheral((BlindsBlockEntity) be), ModBlockEntities.BLINDS);
		registrar.register(
			(be, side) -> new VendingMachinePeripheral((VendingMachineBlockEntity) be), ModBlockEntities.VENDING_MACHINE);
		registrar.register(
			(be, side) -> new ThermostatPeripheral((ThermostatBlockEntity) be), ModBlockEntities.THERMOSTAT);
		registrar.register(
			(be, side) -> new SmartHomeServerPeripheral((com.ccfurniture.blockentity.SmartHomeServerBlockEntity) be), ModBlockEntities.SMARTHOME_SERVER);
		registrar.register(
			(be, side) -> new SmartComputerPeripheral((SmartComputerBlockEntity) be), ModBlockEntities.SMART_COMPUTER);
		registrar.register(
			(be, side) -> new RestaurantServerPeripheral((com.ccfurniture.blockentity.RestaurantServerBlockEntity) be), ModBlockEntities.RESTAURANT_SERVER);
		registrar.register(
			(be, side) -> new KitchenScreenPeripheral((com.ccfurniture.blockentity.KitchenScreenBlockEntity) be), ModBlockEntities.KITCHEN_SCREEN);
		registrar.register(
			(be, side) -> new TableScreenPeripheral((com.ccfurniture.blockentity.TableScreenBlockEntity) be), ModBlockEntities.TABLE_SCREEN);
	}

	private FurniturePeripherals() {}
}
