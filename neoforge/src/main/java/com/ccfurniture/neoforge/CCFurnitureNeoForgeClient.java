package com.ccfurniture.neoforge;

import com.ccfurniture.client.CCFurnitureClient;
import com.ccfurniture.platform.ClientPlatform;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Only loaded on a client. */
final class CCFurnitureNeoForgeClient {
	static void register(IEventBus bus) {
		bus.addListener(EntityRenderersEvent.RegisterRenderers.class,
			event -> ClientPlatform.during(event, CCFurnitureClient::registerRenderers));
		bus.addListener(RegisterMenuScreensEvent.class,
			event -> ClientPlatform.during(event, CCFurnitureClient::registerScreens));
		bus.addListener(FMLClientSetupEvent.class,
			event -> event.enqueueWork(CCFurnitureClient::registerOther));
	}
}
