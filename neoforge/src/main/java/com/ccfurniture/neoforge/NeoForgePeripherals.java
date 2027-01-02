package com.ccfurniture.neoforge;

import com.ccfurniture.CCFurniture;
import com.ccfurniture.compat.FurniturePeripherals;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.Direction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.function.BiFunction;

/** Only loaded when CC: Tweaked is installed. */
final class NeoForgePeripherals {
	static void register(IEventBus bus) {
		bus.addListener(RegisterCapabilitiesEvent.class, event -> {
			FurniturePeripherals.register(new FurniturePeripherals.Registrar() {
				@Override
				public <T extends BlockEntity> void register(BiFunction<T, Direction, IPeripheral> provider, BlockEntityType<T> type) {
					event.registerBlockEntity(PeripheralCapability.get(), type, provider::apply);
				}
			});
			CCFurniture.LOGGER.info("CC: Tweaked found - furniture peripherals registered.");
		});
	}
}
