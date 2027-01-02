package com.ccfurniture.platform;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;

/** A screen that sends extra data to the client when it opens. Open it with {@link Platform#openMenu}. */
public interface ModMenuFactory extends NamedScreenHandlerFactory {
	void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf);
}
