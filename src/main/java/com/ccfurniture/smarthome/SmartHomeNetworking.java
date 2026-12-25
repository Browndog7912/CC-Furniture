package com.ccfurniture.smarthome;

import com.ccfurniture.CCFurniture;
import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.screen.HomeViewScreenHandler;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.Identifier;

/** Client -> server packets of the HomeView: renaming a device (the one thing that needs typed text). */
public final class SmartHomeNetworking {
	public static final Identifier RENAME = CCFurniture.id("smarthome_rename");

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(RENAME, (server, player, handler, buf, responseSender) -> {
			int index = buf.readInt();
			String name = buf.readString(SmartHomeServerBlockEntity.MAX_DEVICE_NAME * 4);
			server.execute(() -> {
				if (player.currentScreenHandler instanceof HomeViewScreenHandler h) h.rename(player, index, name);
			});
		});
	}

	private SmartHomeNetworking() {}
}
