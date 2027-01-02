package com.ccfurniture.platform;

import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.function.Consumer;

public final class ClientPlatform {
	/** Set while NeoForge's registration events are running. */
	private static EntityRenderersEvent.RegisterRenderers renderers;
	private static RegisterMenuScreensEvent screens;

	public static void during(EntityRenderersEvent.RegisterRenderers event, Runnable register) {
		renderers = event;
		register.run();
		renderers = null;
	}

	public static void during(RegisterMenuScreensEvent event, Runnable register) {
		screens = event;
		register.run();
		screens = null;
	}

	public static void sendToServer(Identifier id, PacketByteBuf buf) {
		PacketDistributor.sendToServer(Payload.of(id, buf));
	}

	public static void clientReceiver(Identifier id, ClientReceiver receiver) {
		Net.CLIENT_RECEIVERS.put(id, receiver);
	}

	static void deliver(ClientReceiver receiver, Payload payload) {
		receiver.receive(MinecraftClient.getInstance(), payload.buf());
	}

	public static void onEndTick(Consumer<MinecraftClient> action) {
		NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> action.accept(MinecraftClient.getInstance()));
	}

	public static void onDisconnect(Runnable action) {
		NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> action.run());
	}

	public static <T extends BlockEntity> void blockEntityRenderer(BlockEntityType<? extends T> type,
			BlockEntityRendererFactory<T> factory) {
		renderers.registerBlockEntityRenderer(type, factory);
	}

	public static <T extends Entity> void entityRenderer(EntityType<? extends T> type, EntityRendererFactory<T> factory) {
		renderers.registerEntityRenderer(type, factory);
	}

	public static <H extends ScreenHandler, S extends Screen & ScreenHandlerProvider<H>> void screen(
			ScreenHandlerType<? extends H> type, ScreenMaker<H, S> maker) {
		screens.<H, S>register(type, maker::create);
	}

	public static void translucent(Block block) {
		RenderLayers.setRenderLayer(block, RenderLayer.getTranslucent());
	}

	private ClientPlatform() {}
}
