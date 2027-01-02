package com.ccfurniture.platform;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
//#if MC >= 12100
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.packet.CustomPayload;
//#endif
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class Net {
	public static PacketByteBuf newBuf() {
		return PacketByteBufs.create();
	}

//#if MC >= 12100
	/** Call once, on both sides, for every channel the server sends on. */
	public static void declareToClient(Identifier id) {
		CustomPayload.Id<Payload> type = new CustomPayload.Id<>(id);
		PayloadTypeRegistry.playS2C().register(type, Payload.codec(type));
	}

	public static void serverReceiver(Identifier id, ServerReceiver receiver) {
		CustomPayload.Id<Payload> type = new CustomPayload.Id<>(id);
		PayloadTypeRegistry.playC2S().register(type, Payload.codec(type));
		ServerPlayNetworking.registerGlobalReceiver(type,
			(payload, context) -> receiver.receive(context.server(), context.player(), payload.buf()));
	}

	public static void sendToPlayer(ServerPlayerEntity player, Identifier id, PacketByteBuf buf) {
		ServerPlayNetworking.send(player, Payload.of(id, buf));
	}

//#else
	public static void declareToClient(Identifier id) {}

	public static void serverReceiver(Identifier id, ServerReceiver receiver) {
		ServerPlayNetworking.registerGlobalReceiver(id,
			(server, player, handler, buf, responseSender) -> receiver.receive(server, player, buf));
	}

	public static void sendToPlayer(ServerPlayerEntity player, Identifier id, PacketByteBuf buf) {
		ServerPlayNetworking.send(player, id, buf);
	}

//#endif
	private Net() {}
}
