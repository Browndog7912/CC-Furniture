package com.ccfurniture.screen;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.inventory.Inventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;

/** A block entity that uses the machine GUI. */
public interface Machine extends ExtendedScreenHandlerFactory {
	/** Why the machine can or can't start; shown in the GUI. */
	enum Status { READY, RUNNING, NEED_ITEMS, NEED_WATER, NEED_BEANS, CUPS_FULL }

	MachineKind kind();

	Inventory machineInventory();

	Status status();

	boolean start();

	int getProgress();

	default int getWater() { return 0; }

	@Override
	default void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf) {
		buf.writeEnumConstant(kind());
	}
}
