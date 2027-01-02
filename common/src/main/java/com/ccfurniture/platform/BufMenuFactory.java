package com.ccfurniture.platform;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;

/** Builds the client side of a screen from the data a {@link ModMenuFactory} wrote. */
public interface BufMenuFactory<T extends ScreenHandler> {
	T create(int syncId, PlayerInventory inventory, PacketByteBuf buf);
}
