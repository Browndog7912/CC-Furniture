package com.ccfurniture.client;

import com.ccfurniture.block.ModBlocks;
import com.ccfurniture.blockentity.ModBlockEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;

public class CCFurnitureClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		RemoteClient.register();
		BlockEntityRendererFactories.register(ModBlockEntities.KITCHEN_HOOD, KitchenHoodRenderer::new);
		BlockEntityRendererFactories.register(ModBlockEntities.FAN, FanRenderer::new);
		BlockEntityRendererFactories.register(ModBlockEntities.CEILING_FAN, CeilingFanRenderer::new);
		BlockEntityRendererFactories.register(ModBlockEntities.WASHING_MACHINE, WashingMachineRenderer::new);
		BlockEntityRendererFactories.register(ModBlockEntities.WALL_SHELF, WallShelfRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(
			com.ccfurniture.entity.ModEntities.SEAT, SeatRenderer::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.MAILBOX, MailboxScreen::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.COLLECTION_BOX, CollectionBoxScreen::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.VENDING_SHOP, VendingShopScreen::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.VENDING_OWNER, VendingOwnerScreen::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.MACHINE, MachineScreen::new);
		BlockEntityRendererFactories.register(ModBlockEntities.THERMOSTAT, ThermostatRenderer::new);
		BlockEntityRendererFactories.register(ModBlockEntities.ALARM_CLOCK, AlarmClockRenderer::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.ALARM_CLOCK, AlarmClockScreen::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.THERMOSTAT, ThermostatScreen::new);
		BlockEntityRendererFactories.register(ModBlockEntities.KITCHEN_SCREEN, KitchenScreenRenderer::new);
		BlockEntityRendererFactories.register(ModBlockEntities.TABLE_SCREEN, TableScreenRenderer::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.KITCHEN_ORDERS, KitchenOrdersScreen::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.RESTAURANT_SERVER, RestaurantServerScreen::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.TABLE_ORDER, TableOrderScreen::new);
		BlockEntityRendererFactories.register(ModBlockEntities.HOME_VIEW, HomeViewRenderer::new);
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.HOME_VIEW, HomeViewScreen::new);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(
			com.ccfurniture.smarthome.CameraNetworking.VIEW, (client, handler, buf, responseSender) -> {
				int start = buf.readInt();
				int count = buf.readInt();
				java.util.List<CameraViewScreen.Cam> cameras = new java.util.ArrayList<>();
				for (int i = 0; i < count; i++) cameras.add(new CameraViewScreen.Cam(buf.readBlockPos(), buf.readString(64), buf.readInt(), buf.readString(64)));
				client.execute(() -> {
					// only as an answer to a click on an open HomeView, or to the TV remote
					boolean homeView = client.currentScreen instanceof HomeViewScreen;
					boolean remote = client.currentScreen instanceof RemoteScreen || client.currentScreen == null;
					if (cameras.isEmpty() || client.player == null || !homeView && !remote) return;
					if (homeView) client.player.closeHandledScreen();
					client.setScreen(new CameraViewScreen(cameras, start));
				});
			});
		HandledScreens.register(com.ccfurniture.screen.ModScreenHandlers.SMARTHOME_SERVER, SmartHomeServerScreen::new);
		// the blender jar is translucent glass
		BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BLENDER, RenderLayer.getTranslucent());
	}
}
