package com.ccfurniture.fabric;

import com.ccfurniture.CCFurniture;
import net.fabricmc.api.ModInitializer;

public class CCFurnitureFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		CCFurniture.loadConfig();
		CCFurniture.registerItems();
		CCFurniture.registerBlocks();
		CCFurniture.registerBlockEntities();
		CCFurniture.registerEntities();
		CCFurniture.registerMenus();
		CCFurniture.registerItemGroup();
		CCFurniture.registerNetworking();
		CCFurniture.registerEvents();
		if (CCFurniture.hasComputerCraft()) FabricPeripherals.register();
	}
}
