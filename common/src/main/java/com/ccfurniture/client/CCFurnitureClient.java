package com.ccfurniture.client;

import com.ccfurniture.platform.ClientPlatform;
import com.ccfurniture.block.ModBlocks;
import com.ccfurniture.blockentity.ModBlockEntities;

public final class CCFurnitureClient {
	public static void init() {
		RemoteClient.register();
		ClientPlatform.blockEntityRenderer(ModBlockEntities.KITCHEN_HOOD, KitchenHoodRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.FAN, FanRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.CEILING_FAN, CeilingFanRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.WASHING_MACHINE, WashingMachineRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.WALL_SHELF, WallShelfRenderer::new);
		ClientPlatform.entityRenderer(
			com.ccfurniture.entity.ModEntities.SEAT, SeatRenderer::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.MAILBOX, MailboxScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.COLLECTION_BOX, CollectionBoxScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.VENDING_SHOP, VendingShopScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.VENDING_OWNER, VendingOwnerScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.MACHINE, MachineScreen::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.THERMOSTAT, ThermostatRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.ALARM_CLOCK, AlarmClockRenderer::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.ALARM_CLOCK, AlarmClockScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.THERMOSTAT, ThermostatScreen::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.KITCHEN_SCREEN, KitchenScreenRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.TABLE_SCREEN, TableScreenRenderer::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.KITCHEN_ORDERS, KitchenOrdersScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.RESTAURANT_SERVER, RestaurantServerScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.TABLE_ORDER, TableOrderScreen::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.HOME_VIEW, HomeViewRenderer::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.HOME_VIEW, HomeViewScreen::new);
		ClientPlatform.clientReceiver(
			com.ccfurniture.smarthome.CameraNetworking.VIEW, (client, buf) -> {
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
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.SMARTHOME_SERVER, SmartHomeServerScreen::new);
		// the blender jar is translucent glass
		ClientPlatform.translucent(ModBlocks.BLENDER);
	}
}
