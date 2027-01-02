package com.ccfurniture.client;

import com.ccfurniture.platform.ClientPlatform;
import com.ccfurniture.block.ModBlocks;
import com.ccfurniture.blockentity.ModBlockEntities;

public final class CCFurnitureClient {
	// Split up because NeoForge has a separate moment for each of these.
	public static void registerRenderers() {
		ClientPlatform.blockEntityRenderer(ModBlockEntities.KITCHEN_HOOD, KitchenHoodRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.FAN, FanRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.CEILING_FAN, CeilingFanRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.WASHING_MACHINE, WashingMachineRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.WALL_SHELF, WallShelfRenderer::new);
		ClientPlatform.entityRenderer(
			com.ccfurniture.entity.ModEntities.SEAT, SeatRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.THERMOSTAT, ThermostatRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.ALARM_CLOCK, AlarmClockRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.KITCHEN_SCREEN, KitchenScreenRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.TABLE_SCREEN, TableScreenRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.MENU_BOARD, MenuBoardRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.HOTEL_DOOR, HotelDoorRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.HOTEL_DESK, HotelDeskRenderer::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.HOTEL_SERVER, HotelServerScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.HOTEL_DESK, HotelDeskScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.ROOM_NUMBER, RoomNumberScreen::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.COUNTER_SCREEN, TableScreenRenderer::new);
		ClientPlatform.blockEntityRenderer(ModBlockEntities.HOME_VIEW, HomeViewRenderer::new);
	}

	public static void registerScreens() {
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.MAILBOX, MailboxScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.SMARTHOME_SERVER, SmartHomeServerScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.COLLECTION_BOX, CollectionBoxScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.VENDING_SHOP, VendingShopScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.VENDING_OWNER, VendingOwnerScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.MACHINE, MachineScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.ALARM_CLOCK, AlarmClockScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.THERMOSTAT, ThermostatScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.KITCHEN_ORDERS, KitchenOrdersScreen::new);
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.RESTAURANT_SERVER, RestaurantServerScreen::new);
		// one handler, two looks: the self-service tablet has its own screen
		ClientPlatform.<com.ccfurniture.screen.TableOrderScreenHandler,
			net.minecraft.client.gui.screen.ingame.HandledScreen<com.ccfurniture.screen.TableOrderScreenHandler>>screen(
			com.ccfurniture.screen.ModScreenHandlers.TABLE_ORDER, (handler, inventory, title) ->
				handler.mode() == com.ccfurniture.screen.TableOrderScreenHandler.MODE_KIOSK
					? new KioskOrderScreen(handler, inventory, title) : new TableOrderScreen(handler, inventory, title));
		ClientPlatform.screen(com.ccfurniture.screen.ModScreenHandlers.HOME_VIEW, HomeViewScreen::new);
	}

	public static void registerOther() {
		RemoteClient.register();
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
		// the blender jar is translucent glass
		ClientPlatform.translucent(ModBlocks.BLENDER);
		ClientPlatform.translucent(ModBlocks.SNACK_COUNTER);
	}
}
