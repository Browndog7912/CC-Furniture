package com.ccfurniture.fabric;

import com.ccfurniture.client.CCFurnitureClient;
import net.fabricmc.api.ClientModInitializer;

public class CCFurnitureFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		CCFurnitureClient.registerRenderers();
		CCFurnitureClient.registerScreens();
		CCFurnitureClient.registerOther();
	}
}
