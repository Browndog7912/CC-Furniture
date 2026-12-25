package com.ccfurniture.screen;

import com.ccfurniture.CCFurniture;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;

public final class ModScreenHandlers {
	public static final ScreenHandlerType<MailboxScreenHandler> MAILBOX = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("mailbox"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new MailboxScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<CollectionBoxScreenHandler> COLLECTION_BOX = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("collection_box"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new CollectionBoxScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<VendingShopScreenHandler> VENDING_SHOP = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("vending_shop"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new VendingShopScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<VendingOwnerScreenHandler> VENDING_OWNER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("vending_owner"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new VendingOwnerScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<MachineScreenHandler> MACHINE = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("machine"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new MachineScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<AlarmClockScreenHandler> ALARM_CLOCK = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("alarm_clock"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new AlarmClockScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<ThermostatScreenHandler> THERMOSTAT = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("thermostat"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new ThermostatScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<KitchenOrdersScreenHandler> KITCHEN_ORDERS = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("kitchen_orders"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new KitchenOrdersScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<RestaurantServerScreenHandler> RESTAURANT_SERVER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("restaurant_server"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new RestaurantServerScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<TableOrderScreenHandler> TABLE_ORDER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("table_order"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new TableOrderScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<HomeViewScreenHandler> HOME_VIEW = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("home_view"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new HomeViewScreenHandler(syncId, inv, buf)));

	public static final ScreenHandlerType<SmartHomeServerScreenHandler> SMARTHOME_SERVER = Registry.register(
		Registries.SCREEN_HANDLER, CCFurniture.id("smarthome_server"),
		new ExtendedScreenHandlerType<>((syncId, inv, buf) -> new SmartHomeServerScreenHandler(syncId, inv, buf)));

	public static void register() {
		// Touching this class runs the static initializer above.
	}

	private ModScreenHandlers() {}
}
