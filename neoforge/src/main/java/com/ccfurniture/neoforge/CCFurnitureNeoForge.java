package com.ccfurniture.neoforge;

import com.ccfurniture.CCFurniture;
import com.ccfurniture.platform.Net;
import net.minecraft.registry.RegistryKeys;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(CCFurniture.MOD_ID)
public class CCFurnitureNeoForge {
	public CCFurnitureNeoForge(IEventBus bus) {
		CCFurniture.loadConfig();
		CCFurniture.registerNetworking();
		CCFurniture.registerEvents();

		// content has to be created while its registry is open
		bus.addListener(RegisterEvent.class, event -> {
			Object key = event.getRegistryKey();
			if (key == RegistryKeys.BLOCK) CCFurniture.registerBlocks();
			else if (key == RegistryKeys.ITEM) CCFurniture.registerItems();
			else if (key == RegistryKeys.BLOCK_ENTITY_TYPE) CCFurniture.registerBlockEntities();
			else if (key == RegistryKeys.ENTITY_TYPE) CCFurniture.registerEntities();
			else if (key == RegistryKeys.SCREEN_HANDLER) CCFurniture.registerMenus();
			else if (key == RegistryKeys.ITEM_GROUP) CCFurniture.registerItemGroup();
		});
		bus.addListener(Net::registerPayloads);

		if (CCFurniture.hasComputerCraft()) NeoForgePeripherals.register(bus);
		if (FMLEnvironment.dist == Dist.CLIENT) CCFurnitureNeoForgeClient.register(bus);
	}
}
