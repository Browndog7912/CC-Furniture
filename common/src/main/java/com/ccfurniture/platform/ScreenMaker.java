package com.ccfurniture.platform;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;

public interface ScreenMaker<H extends ScreenHandler, S extends Screen & ScreenHandlerProvider<H>> {
	S create(H handler, PlayerInventory inventory, Text title);
}
