package com.ccfurniture.smarthome;

import com.ccfurniture.platform.Net;
import com.ccfurniture.CCFurniture;
import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.screen.HomeViewScreenHandler;
import net.minecraft.util.Identifier;

/** Client -> server packets of the HomeView: renaming a device (the one thing that needs typed text). */
public final class SmartHomeNetworking {
	public static final Identifier RENAME = CCFurniture.id("smarthome_rename");

	public static void register() {
		Net.serverReceiver(RENAME, (server, player, buf) -> {
			int kind = buf.readInt();    // 0 = a device; server GUI only: 2 = a widget, 3 = a room; HomeView only: 4 = a note
			int index = buf.readInt();
			String name = buf.readString(SmartHomeServerBlockEntity.MAX_DEVICE_NAME * 4);
			server.execute(() -> {
				if (player.currentScreenHandler instanceof HomeViewScreenHandler h) {
					if (kind == 0) h.rename(player, index, name);
					else if (kind == 4) h.setNote(player, index, name);
				} else if (player.currentScreenHandler instanceof com.ccfurniture.screen.SmartHomeServerScreenHandler s) {
					s.rename(player, kind, index, name);
				}
			});
		});
	}

	private SmartHomeNetworking() {}
}
