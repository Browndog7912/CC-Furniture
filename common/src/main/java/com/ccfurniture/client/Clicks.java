package com.ccfurniture.client;

import com.ccfurniture.platform.ClientPlatform;
import com.ccfurniture.platform.Net;
import com.ccfurniture.util.ButtonNetworking;
import net.minecraft.network.PacketByteBuf;

/** Sends a screen button click whose id may not fit in vanilla's packet. */
final class Clicks {
	static void send(int syncId, int id) {
		PacketByteBuf buf = Net.newBuf();
		buf.writeInt(syncId);
		buf.writeInt(id);
		ClientPlatform.sendToServer(ButtonNetworking.CLICK, buf);
	}

	private Clicks() {}
}
