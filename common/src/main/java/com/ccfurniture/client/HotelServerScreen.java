package com.ccfurniture.client;

import com.ccfurniture.screen.HotelServerScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** The owner's hotel settings. */
public class HotelServerScreen extends HandledScreen<HotelServerScreenHandler> {
	private ButtonWidget terminal;

	public HotelServerScreen(HotelServerScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 176;
		this.backgroundHeight = HotelServerScreenHandler.HEIGHT;
	}

	private ButtonWidget button(Text label, int id, int left, int top, int width, int height) {
		return addDrawableChild(ButtonWidget.builder(label, b -> Clicks.send(handler.syncId, id))
			.dimensions(x + left, y + top, width, height).build());
	}

	@Override
	protected void init() {
		super.init();
		button(Text.literal("-10"), HotelServerScreenHandler.PRICE_DOWN_TEN, 90, 18, 22, 14);
		button(Text.literal("-1"), HotelServerScreenHandler.PRICE_DOWN, 112, 18, 18, 14);
		button(Text.literal("+1"), HotelServerScreenHandler.PRICE_UP, 130, 18, 18, 14);
		button(Text.literal("+10"), HotelServerScreenHandler.PRICE_UP_TEN, 148, 18, 22, 14);
		button(Text.literal("-"), HotelServerScreenHandler.NIGHTS_DOWN, 130, 36, 18, 14);
		button(Text.literal("+"), HotelServerScreenHandler.NIGHTS_UP, 148, 36, 22, 14);
		terminal = button(Text.empty(), HotelServerScreenHandler.TERMINAL, 8, 84, 160, 14);
		button(Text.translatable("gui.cc_furniture.server.collect"), HotelServerScreenHandler.COLLECT, 120, 102, 48, 14);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		terminal.setMessage(Text.translatable("gui.cc_furniture.hotel.terminal_" + (handler.terminalOwnerOnly() ? "owner" : "anyone")));
//#if MC < 12002
		renderBackground(context);
//#endif
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		GuiDraw.panel(context, x, y, backgroundWidth, backgroundHeight);
		GuiDraw.slot(context, x + 61, y + 62);
		GuiDraw.inventorySlots(context, x, y, HotelServerScreenHandler.INV_Y - 1);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, 8, 6, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.hotel.price", handler.price()), 8, 21, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.hotel.max_nights", handler.maxNights()), 8, 39, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.server.currency"), 8, 67, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.hotel.rooms", handler.occupied(), handler.rooms()), 8, 53, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.server.earnings", handler.earnings()), 8, 105, 0x404040, false);
		context.drawText(textRenderer, playerInventoryTitle, 8, HotelServerScreenHandler.INV_Y - 10, 0x404040, false);
	}
}
