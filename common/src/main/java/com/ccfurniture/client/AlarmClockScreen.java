package com.ccfurniture.client;

import com.ccfurniture.screen.AlarmClockScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** Pick the time source (in-game or server) and the format (12 or 24 hour). The chosen button is greyed out. */
public class AlarmClockScreen extends HandledScreen<AlarmClockScreenHandler> {
	private ButtonWidget gameTime, serverTime, hour12, hour24;

	public AlarmClockScreen(AlarmClockScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 176;
		this.backgroundHeight = 98;
	}

	@Override
	protected void init() {
		super.init();
		titleX = (backgroundWidth - textRenderer.getWidth(title)) / 2;
		titleY = 6;
		gameTime = button("gui.cc_furniture.alarm_clock.game_time", AlarmClockScreenHandler.BUTTON_GAME_TIME, 8, 34);
		serverTime = button("gui.cc_furniture.alarm_clock.server_time", AlarmClockScreenHandler.BUTTON_SERVER_TIME, 90, 34);
		hour12 = button("gui.cc_furniture.alarm_clock.hour_12", AlarmClockScreenHandler.BUTTON_12_HOUR, 8, 72);
		hour24 = button("gui.cc_furniture.alarm_clock.hour_24", AlarmClockScreenHandler.BUTTON_24_HOUR, 90, 72);
	}

	private ButtonWidget button(String key, int id, int left, int top) {
		return addDrawableChild(ButtonWidget.builder(Text.translatable(key),
				b -> client.interactionManager.clickButton(handler.syncId, id))
			.dimensions(x + left, y + top, 78, 20).build());
	}

	@Override
	protected void handledScreenTick() {
		super.handledScreenTick();
		gameTime.active = handler.isServerTime();
		serverTime.active = !handler.isServerTime();
		hour12.active = handler.isTwentyFourHour();
		hour24.active = !handler.isTwentyFourHour();
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
//#if MC < 12002
		renderBackground(context);
//#endif
		super.render(context, mouseX, mouseY, delta);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		int x1 = x + backgroundWidth;
		int y1 = y + backgroundHeight;
		context.fill(x, y, x1, y1, 0xFFC6C6C6);
		context.fill(x, y, x1, y + 1, 0xFFFFFFFF);
		context.fill(x, y, x + 1, y1, 0xFFFFFFFF);
		context.fill(x, y1 - 1, x1, y1, 0xFF555555);
		context.fill(x1 - 1, y, x1, y1, 0xFF555555);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.alarm_clock.source"), x + 8, y + 22, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.alarm_clock.format"), x + 8, y + 60, 0x404040, false);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, titleX, titleY, 0x404040, false);
	}
}
