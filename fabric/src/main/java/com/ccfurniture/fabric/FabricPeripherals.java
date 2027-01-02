package com.ccfurniture.fabric;

import com.ccfurniture.CCFurniture;
import com.ccfurniture.compat.FurniturePeripherals;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralLookup;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.Direction;

import java.util.function.BiFunction;

/** Only loaded when CC: Tweaked is installed. */
final class FabricPeripherals {
	static void register() {
		FurniturePeripherals.register(new FurniturePeripherals.Registrar() {
			@Override
			public <T extends BlockEntity> void register(BiFunction<T, Direction, IPeripheral> provider, BlockEntityType<T> type) {
				PeripheralLookup.get().registerForBlockEntity(provider::apply, type);
			}
		});
		CCFurniture.LOGGER.info("CC: Tweaked found - furniture peripherals registered.");
	}
}
