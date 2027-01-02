package com.ccfurniture.client;

import com.ccfurniture.screen.RestaurantServerScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** The owner's settings: dishes, prices, categories, currency, earnings and today's pick. */
public class RestaurantServerScreen extends HandledScreen<RestaurantServerScreenHandler> {
	private int selected;
	private ButtonWidget categoryButton;

	public RestaurantServerScreen(RestaurantServerScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 176;
		this.backgroundHeight = RestaurantServerScreenHandler.HEIGHT;
	}

	@Override
	protected void init() {
		super.init();
		priceButton(Text.literal("-10"), 0, 6, 24);
		priceButton(Text.literal("-1"), 1, 32, 20);
		priceButton(Text.literal("+1"), 2, 54, 20);
		priceButton(Text.literal("+10"), 3, 76, 24);
		priceButton(Text.translatable("gui.cc_furniture.server.remove"), RestaurantServerScreenHandler.CLEAR, 102, 40);
		categoryButton = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> client.interactionManager.clickButton(
				handler.syncId, selected * RestaurantServerScreenHandler.ACTIONS + RestaurantServerScreenHandler.CATEGORY))
			.dimensions(x + 6, y + 122, 80, 14).build());
		plain(Text.literal("<"), RestaurantServerScreenHandler.PAGE_PREV, 92, 122, 18, 14);
		plain(Text.literal(">"), RestaurantServerScreenHandler.PAGE_NEXT, 138, 122, 18, 14);
		plain(Text.translatable("gui.cc_furniture.server.collect"), RestaurantServerScreenHandler.COLLECT, 84, 150, 40, 14);
		plain(Text.translatable("gui.cc_furniture.server.reroll"), RestaurantServerScreenHandler.REROLL, 126, 150, 44, 14);
		maxButton("-", RestaurantServerScreenHandler.MAX_DOWN, RestaurantServerScreenHandler.MAX_DOWN_TEN, 145);
		maxButton("+", RestaurantServerScreenHandler.MAX_UP, RestaurantServerScreenHandler.MAX_UP_TEN, 159);
	}

	/** - or + for the most items in one order; with Shift it steps by 10. */
	private void maxButton(String label, int one, int ten, int left) {
		addDrawableChild(ButtonWidget.builder(Text.literal(label), b ->
				client.interactionManager.clickButton(handler.syncId, hasShiftDown() ? ten : one))
			.dimensions(x + left, y + 4, 12, 13).build());
	}

	private void plain(Text label, int id, int left, int top, int width, int height) {
		addDrawableChild(ButtonWidget.builder(label, b -> client.interactionManager.clickButton(handler.syncId, id))
			.dimensions(x + left, y + top, width, height).build());
	}

	private void priceButton(Text label, int action, int left, int width) {
		addDrawableChild(ButtonWidget.builder(label, b -> client.interactionManager.clickButton(
				handler.syncId, selected * RestaurantServerScreenHandler.ACTIONS + action))
			.dimensions(x + left, y + 106, width, 14).build());
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		for (int i = 0; i < RestaurantServerScreenHandler.CELLS; i++) {
			int cx = x + RestaurantServerScreenHandler.cellX(i), cy = y + RestaurantServerScreenHandler.cellY(i);
			if (mouseX >= cx && mouseX < cx + 42 && mouseY >= cy && mouseY < cy + 26) selected = i;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		categoryButton.setMessage(Text.translatable("gui.cc_furniture.server.category",
			Text.translatable("gui.cc_furniture.cat_" + handler.category(selected))));
//#if MC < 12002
		renderBackground(context);
//#endif
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		GuiDraw.panel(context, x, y, backgroundWidth, backgroundHeight);
		for (int i = 0; i < RestaurantServerScreenHandler.CELLS; i++) {
			int cx = x + RestaurantServerScreenHandler.cellX(i), cy = y + RestaurantServerScreenHandler.cellY(i);
			context.fill(cx, cy, cx + 42, cy + 26, i == selected ? 0xFFE0A000 : 0xFF707070);
			context.fill(cx + 1, cy + 1, cx + 41, cy + 25, 0xFFA8A8A8);
			GuiDraw.slot(context, cx + 1, cy + 1);
		}
		GuiDraw.slot(context, x + 61, y + 140);
		GuiDraw.inventorySlots(context, x, y, RestaurantServerScreenHandler.INV_Y - 1);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, 8, 6, 0x404040, false);
		Text max = Text.translatable("gui.cc_furniture.server.max_items", handler.maxItems());
		context.drawText(textRenderer, max, 142 - textRenderer.getWidth(max), 7, 0x404040, false);
		for (int i = 0; i < RestaurantServerScreenHandler.CELLS; i++) {
			if (handler.slots.get(i).getStack().isEmpty()) continue;
			int cx = RestaurantServerScreenHandler.cellX(i), cy = RestaurantServerScreenHandler.cellY(i);
			context.drawText(textRenderer, String.valueOf(handler.price(i)), cx + 22, cy + 4, 0x202020, false);
			context.drawText(textRenderer, Text.translatable("gui.cc_furniture.cat_short_" + handler.category(i)),
				cx + 22, cy + 14, 0x2A5A9A, false);
		}
		context.drawText(textRenderer, Text.literal((handler.page() + 1) + "/" + RestaurantServerScreenHandler.PAGES), 113, 125, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.server.currency"), 8, 145, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.server.earnings", handler.earnings()), 84, 141, 0x404040, false);
		context.drawText(textRenderer, playerInventoryTitle, 8, RestaurantServerScreenHandler.INV_Y - 10, 0x404040, false);
	}
}
