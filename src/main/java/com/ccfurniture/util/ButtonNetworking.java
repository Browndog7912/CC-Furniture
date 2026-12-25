package com.ccfurniture.util;

import com.ccfurniture.CCFurniture;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.Identifier;

/**
 * Screen button clicks with a full int id. Vanilla 1.20.4 sends a button id to a multiplayer server as one byte
 * (MC-265709), so screens whose ids go past 127 use this instead.
 */
public final class ButtonNetworking {
	public static final Identifier CLICK = CCFurniture.id("button_click");

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(CLICK, (server, player, handler, buf, responseSender) -> {
			int syncId = buf.readInt();
			int id = buf.readInt();
			server.execute(() -> {
				// the same checks vanilla makes for its own button packet
				ScreenHandler screen = player.currentScreenHandler;
				if (screen.syncId != syncId || player.isSpectator() || !screen.canUse(player)) return;
				if (screen.onButtonClick(player, id)) screen.sendContentUpdates();
			});
		});
	}

	private ButtonNetworking() {}
}
