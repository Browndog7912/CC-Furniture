package com.ccfurniture.platform;

import net.minecraft.client.MinecraftClient;
import net.minecraft.network.PacketByteBuf;

/** Read the buffer straight away, then use client.execute. */
public interface ClientReceiver {
	void receive(MinecraftClient client, PacketByteBuf buf);
}
