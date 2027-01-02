package com.ccfurniture.client;

import com.ccfurniture.restaurant.KitchenOrder;
import com.ccfurniture.screen.KitchenOrdersScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** The kitchen's tickets: one row each, with a button that moves the order on. */
public class KitchenOrdersScreen extends HandledScreen<KitchenOrdersScreenHandler> {
	private static final int[] ROW_COLOR = {0xFF6B3A3A, 0xFF6B5A22, 0xFF2F6B3C};
	private ButtonWidget clearCalls;
	private final ButtonWidget[] advance = new ButtonWidget[KitchenOrdersScreenHandler.ROWS];

	public KitchenOrdersScreen(KitchenOrdersScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 176;
		this.backgroundHeight = 194;
	}

	@Override
	protected void init() {
		super.init();
		for (int r = 0; r < KitchenOrdersScreenHandler.ROWS; r++) {
			final int row = r;
			advance[r] = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
				int id = handler.rowId(row);
				if (id > 0) Clicks.send(handler.syncId, id);
			}).dimensions(x + 142, y + 28 + r * 22, 32, 18).build());
		}
		clearCalls = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cc_furniture.kitchen.clear_calls"), b ->
			client.interactionManager.clickButton(handler.syncId, KitchenOrdersScreenHandler.CLEAR_CALLS))
			.dimensions(x + 126, y + 13, 44, 12).build());
		addDrawableChild(ButtonWidget.builder(Text.literal("<"), b ->
			client.interactionManager.clickButton(handler.syncId, KitchenOrdersScreenHandler.PREV))
			.dimensions(x + 8, y + 172, 20, 16).build());
		addDrawableChild(ButtonWidget.builder(Text.literal(">"), b ->
			client.interactionManager.clickButton(handler.syncId, KitchenOrdersScreenHandler.NEXT))
			.dimensions(x + 148, y + 172, 20, 16).build());
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		for (int r = 0; r < advance.length; r++) {
			int id = handler.rowId(r);
			advance[r].visible = id > 0;
			if (id > 0) {
				advance[r].setMessage(Text.translatable("gui.cc_furniture.kitchen.action_" + handler.rowStatus(r)));
			}
		}
		clearCalls.visible = handler.callCount() > 0;
//#if MC < 12002
		renderBackground(context);
//#endif
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		GuiDraw.panel(context, x, y, backgroundWidth, backgroundHeight);
		for (int r = 0; r < KitchenOrdersScreenHandler.ROWS; r++) {
			if (handler.rowId(r) <= 0) continue;
			int top = y + 26 + r * 22;
			int status = Math.max(0, Math.min(KitchenOrder.READY, handler.rowStatus(r)));
			context.fill(x + 5, top, x + 171, top + 21, ROW_COLOR[status]);
			for (int c = 0; c < KitchenOrdersScreenHandler.LINES; c++) GuiDraw.slot(context, x + 31 + c * 18, top + 2);
		}
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, 8, 6, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.kitchen.orders", handler.total()), 8, 16, 0x606060, false);
		for (int r = 0; r < KitchenOrdersScreenHandler.ROWS; r++) {
			if (handler.rowId(r) <= 0) continue;
			int top = 26 + r * 22;
			context.drawText(textRenderer, handler.rowTable(r) == 0 ? Text.literal("#" + handler.rowId(r))
				: Text.translatable("gui.cc_furniture.kitchen.table", handler.rowTable(r)), 8, top + 3, 0xFFFFFF, true);
			int age = handler.rowAge(r);
			context.drawText(textRenderer, String.format("%d:%02d", age / 60, age % 60), 8, top + 12, 0xD0D0D0, false);
		}
		if (handler.callCount() > 0) {
			StringBuilder tables = new StringBuilder();
			for (int i = 0; i < handler.callCount(); i++) tables.append(i == 0 ? "" : ", ").append(handler.call(i) == 0
				? Text.translatable("gui.cc_furniture.kitchen.counter").getString() : String.valueOf(handler.call(i)));
			context.drawText(textRenderer, Text.translatable("gui.cc_furniture.kitchen.calls", tables.toString()), 62, 16, 0xB02020, false);
		}
		if (handler.total() == 0) {
			context.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.cc_furniture.kitchen.none"), 88, 90, 0x707070);
		}
		context.drawCenteredTextWithShadow(textRenderer,
			Text.translatable("gui.cc_furniture.kitchen.page", handler.page() + 1, handler.pageCount()), 88, 176, 0x404040);
	}
}
