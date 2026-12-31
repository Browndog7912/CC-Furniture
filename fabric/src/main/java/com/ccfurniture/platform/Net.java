package com.ccfurniture.platform;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class Net {
	public static PacketByteBuf newBuf() {
		return PacketByteBufs.create();
	}

	public static void serverReceiver(Identifier id, ServerReceiver receiver) {
		ServerPlayNetworking.registerGlobalReceiver(id,
			(server, player, handler, buf, responseSender) -> receiver.receive(server, player, buf));
	}

	public static void sendToPlayer(ServerPlayerEntity player, Identifier id, PacketByteBuf buf) {
		ServerPlayNetworking.send(player, id, buf);
	}

	private Net() {}
}
