package com.ccfurniture.platform;

import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.network.PacketByteBuf;
//#if MC >= 12100
import net.minecraft.network.packet.CustomPayload;
//#endif
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

import java.util.function.Consumer;

public final class ClientPlatform {
//#if MC >= 12100
	public static void sendToServer(Identifier id, PacketByteBuf buf) {
		ClientPlayNetworking.send(Payload.of(id, buf));
	}

	public static void clientReceiver(Identifier id, ClientReceiver receiver) {
		ClientPlayNetworking.registerGlobalReceiver(new CustomPayload.Id<Payload>(id),
			(payload, context) -> receiver.receive(context.client(), payload.buf()));
	}

//#else
	public static void sendToServer(Identifier id, PacketByteBuf buf) {
		ClientPlayNetworking.send(id, buf);
	}

	public static void clientReceiver(Identifier id, ClientReceiver receiver) {
		ClientPlayNetworking.registerGlobalReceiver(id,
			(client, handler, buf, responseSender) -> receiver.receive(client, buf));
	}

//#endif
	public static void onEndTick(Consumer<MinecraftClient> action) {
		ClientTickEvents.END_CLIENT_TICK.register(action::accept);
	}

	public static void onDisconnect(Runnable action) {
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> action.run());
	}

	public static <T extends BlockEntity> void blockEntityRenderer(BlockEntityType<? extends T> type,
			BlockEntityRendererFactory<T> factory) {
		BlockEntityRendererFactories.register(type, factory);
	}

	public static <T extends Entity> void entityRenderer(EntityType<? extends T> type, EntityRendererFactory<T> factory) {
		EntityRendererRegistry.register(type, factory);
	}

	public static <H extends ScreenHandler, S extends Screen & ScreenHandlerProvider<H>> void screen(
			ScreenHandlerType<? extends H> type, ScreenMaker<H, S> maker) {
		HandledScreens.<H, S>register(type, maker::create);
	}

	public static void translucent(Block block) {
		BlockRenderLayerMap.INSTANCE.putBlock(block, RenderLayer.getTranslucent());
	}

	private ClientPlatform() {}
}
