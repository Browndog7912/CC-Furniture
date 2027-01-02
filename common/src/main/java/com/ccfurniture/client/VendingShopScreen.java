package com.ccfurniture.client;

import com.ccfurniture.util.Compat;
import com.ccfurniture.screen.VendingShopScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** What customers see: each product, its price and stock, and a Buy button. */
public class VendingShopScreen extends HandledScreen<VendingShopScreenHandler> {
	private static final Identifier TEXTURE = Compat.id("cc_furniture", "textures/gui/vending_shop.png");
	private final ButtonWidget[] buttons = new ButtonWidget[9];

	public VendingShopScreen(VendingShopScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 176;
		this.backgroundHeight = 222;
	}

	@Override
	protected void init() {
		super.init();
		for (int i = 0; i < buttons.length; i++) {
			int product = i;
			buttons[i] = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cc_furniture.vending.buy"),
					b -> client.interactionManager.clickButton(handler.syncId, product))
				.dimensions(x + VendingShopScreenHandler.cellX(i) + 3, y + VendingShopScreenHandler.cellY(i) + 19, 48, 14)
				.build());
		}
		updateButtons();
	}

	private void updateButtons() {
		for (int i = 0; i < buttons.length; i++) {
			buttons[i].active = handler.getAmount(i) > 0 && handler.getStockCount(i) > 0;
		}
	}

	@Override
	protected void handledScreenTick() {
		updateButtons();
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
		context.drawTexture(TEXTURE, x, y, 0, 0, backgroundWidth, backgroundHeight);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, 8, 6, 0x404040, false);
		context.drawText(textRenderer, playerInventoryTitle, 8, 129, 0x404040, false);
		// stock count on the product, price on the currency
		for (int i = 0; i < 9; i++) {
			label(context, i, String.valueOf(handler.getStockCount(i)));
			label(context, 9 + i, String.valueOf(handler.getAmount(i)));
		}
	}

	private void label(DrawContext context, int slotIndex, String text) {
		var slot = handler.slots.get(slotIndex);
		ItemStack stack = slot.getStack();
		if (!stack.isEmpty()) context.drawItemInSlot(textRenderer, stack, slot.x, slot.y, text);
	}
}
