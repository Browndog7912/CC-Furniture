package com.ccfurniture.client;

import com.ccfurniture.util.ButtonNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;

/** Sends a screen button click whose id may not fit in vanilla's packet. */
final class Clicks {
	static void send(int syncId, int id) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeInt(syncId);
		buf.writeInt(id);
		ClientPlayNetworking.send(ButtonNetworking.CLICK, buf);
	}

	private Clicks() {}
}
