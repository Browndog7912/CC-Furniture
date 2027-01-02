package com.ccfurniture.platform;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Channels are noted down first and handed to NeoForge when it asks for them. */
public final class Net {
	private static final Map<Identifier, ServerReceiver> TO_SERVER = new LinkedHashMap<>();
	private static final Set<Identifier> TO_CLIENT = new LinkedHashSet<>();
	/** Filled in on the client only. */
	static final Map<Identifier, ClientReceiver> CLIENT_RECEIVERS = new HashMap<>();

	public static PacketByteBuf newBuf() {
		return new PacketByteBuf(Unpooled.buffer());
	}

	public static void declareToClient(Identifier id) {
		TO_CLIENT.add(id);
	}

	public static void serverReceiver(Identifier id, ServerReceiver receiver) {
		TO_SERVER.put(id, receiver);
	}

	public static void sendToPlayer(ServerPlayerEntity player, Identifier id, PacketByteBuf buf) {
		PacketDistributor.sendToPlayer(player, Payload.of(id, buf));
	}

	public static void registerPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1");
		TO_SERVER.forEach((id, receiver) -> {
			CustomPayload.Id<Payload> type = new CustomPayload.Id<>(id);
			registrar.playToServer(type, Payload.codec(type), (payload, context) -> {
				ServerPlayerEntity player = (ServerPlayerEntity) context.player();
				receiver.receive(player.getServer(), player, payload.buf());
			});
		});
		TO_CLIENT.forEach(id -> {
			CustomPayload.Id<Payload> type = new CustomPayload.Id<>(id);
			registrar.playToClient(type, Payload.codec(type), (payload, context) -> {
				ClientReceiver receiver = CLIENT_RECEIVERS.get(id);
				if (receiver != null) ClientPlatform.deliver(receiver, payload);
			});
		});
	}

	private Net() {}
}
