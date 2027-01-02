package com.ccfurniture.platform;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Read the buffer straight away, then use server.execute for anything that touches the world. */
public interface ServerReceiver {
	void receive(MinecraftServer server, ServerPlayerEntity player, PacketByteBuf buf);
}
