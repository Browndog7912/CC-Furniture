package com.ccfurniture.client;

import com.ccfurniture.screen.RoomNumberScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** The Wrench on a hotel door. */
public class RoomNumberScreen extends HandledScreen<RoomNumberScreenHandler> {
	public RoomNumberScreen(RoomNumberScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 176;
		this.backgroundHeight = 64;
	}

	private ButtonWidget button(Text label, int id, int left, int top, int width, int height) {
		return addDrawableChild(ButtonWidget.builder(label, b -> Clicks.send(handler.syncId, id))
			.dimensions(x + left, y + top, width, height).build());
	}

	@Override
	protected void init() {
		super.init();
		int[] steps = RoomNumberScreenHandler.STEPS;
		for (int i = 0; i < steps.length; i++) {
			button(Text.literal((steps[i] > 0 ? "+" : "") + steps[i]), i, 6 + i * 27 + (i > 2 ? 2 : 0), 38, 27, 18);
		}
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
//#if MC < 12002
		renderBackground(context);
//#endif
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		GuiDraw.panel(context, x, y, backgroundWidth, backgroundHeight);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, 8, 6, 0x404040, false);
		Text room = Text.translatable("gui.cc_furniture.hotel.room", handler.room());
		context.drawText(textRenderer, room, (backgroundWidth - textRenderer.getWidth(room)) / 2, 22, 0x101010, false);
	}
}
