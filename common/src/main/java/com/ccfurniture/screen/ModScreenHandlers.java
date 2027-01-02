package com.ccfurniture.screen;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.CCFurniture;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;

public final class ModScreenHandlers {
	public static final ScreenHandlerType<MailboxScreenHandler> MAILBOX = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("mailbox"),
		Platform.menu((syncId, inv, buf) -> new MailboxScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<CollectionBoxScreenHandler> COLLECTION_BOX = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("collection_box"),
		Platform.menu((syncId, inv, buf) -> new CollectionBoxScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<VendingShopScreenHandler> VENDING_SHOP = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("vending_shop"),
		Platform.menu((syncId, inv, buf) -> new VendingShopScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<VendingOwnerScreenHandler> VENDING_OWNER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("vending_owner"),
		Platform.menu((syncId, inv, buf) -> new VendingOwnerScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<MachineScreenHandler> MACHINE = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("machine"),
		Platform.menu((syncId, inv, buf) -> new MachineScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<AlarmClockScreenHandler> ALARM_CLOCK = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("alarm_clock"),
		Platform.menu((syncId, inv, buf) -> new AlarmClockScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<ThermostatScreenHandler> THERMOSTAT = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("thermostat"),
		Platform.menu((syncId, inv, buf) -> new ThermostatScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<KitchenOrdersScreenHandler> KITCHEN_ORDERS = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("kitchen_orders"),
		Platform.menu((syncId, inv, buf) -> new KitchenOrdersScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<RestaurantServerScreenHandler> RESTAURANT_SERVER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("restaurant_server"),
		Platform.menu((syncId, inv, buf) -> new RestaurantServerScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<TableOrderScreenHandler> TABLE_ORDER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("table_order"),
		Platform.menu((syncId, inv, buf) -> new TableOrderScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<HomeViewScreenHandler> HOME_VIEW = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("home_view"),
		Platform.menu((syncId, inv, buf) -> new HomeViewScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<SmartHomeServerScreenHandler> SMARTHOME_SERVER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("smarthome_server"),
		Platform.menu((syncId, inv, buf) -> new SmartHomeServerScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<HotelServerScreenHandler> HOTEL_SERVER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("hotel_server"),
		Platform.menu((syncId, inv, buf) -> new HotelServerScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<HotelDeskScreenHandler> HOTEL_DESK = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("hotel_desk"),
		Platform.menu((syncId, inv, buf) -> new HotelDeskScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<RoomNumberScreenHandler> ROOM_NUMBER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("room_number"),
		Platform.menu((syncId, inv, buf) -> new RoomNumberScreenHandler(syncId, inv, buf)));

	public static void register() {
		// Touching this class runs the static initializer above.
	}

	private ModScreenHandlers() {}
}
