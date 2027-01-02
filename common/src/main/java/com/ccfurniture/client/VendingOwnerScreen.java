package com.ccfurniture.client;

import com.ccfurniture.util.Compat;
import com.ccfurniture.screen.VendingOwnerScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** The owner's GUI: restock, set prices, collect earnings. */
public class VendingOwnerScreen extends HandledScreen<VendingOwnerScreenHandler> {
	private static final Identifier TEXTURE = Compat.id("cc_furniture", "textures/gui/vending_owner.png");
	/** Column whose price the buttons change. */
	private int selected;

	public VendingOwnerScreen(VendingOwnerScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 176;
		this.backgroundHeight = 236;
	}

	@Override
	protected void init() {
		super.init();
		priceButton(Text.literal("-10"), 0, 52, 22);
		priceButton(Text.literal("-1"), 1, 76, 20);
		priceButton(Text.literal("+1"), 2, 98, 20);
		priceButton(Text.literal("+10"), 3, 120, 22);
		priceButton(Text.translatable("gui.cc_furniture.vending.clear"), VendingOwnerScreenHandler.CLEAR, 144, 28);
	}

	private void priceButton(Text label, int action, int left, int width) {
		addDrawableChild(ButtonWidget.builder(label, b -> client.interactionManager.clickButton(
				handler.syncId, selected * VendingOwnerScreenHandler.ACTIONS + action))
			.dimensions(x + left, y + 96, width, 14).build());
	}

	@Override
	protected void onMouseClick(Slot slot, int slotId, int button, SlotActionType actionType) {
		int column = slotId - VendingOwnerScreenHandler.PRICE_START;
		if (column >= 0 && column < 9) selected = column;
		super.onMouseClick(slot, slotId, button, actionType);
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
		// outline the selected column's price slot
		context.drawBorder(x + 7 + selected * 18, y + VendingOwnerScreenHandler.PRICE_Y - 1, 18, 18, 0xFFE0A000);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, 8, 6, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.vending.price", selected + 1), 8, 99, 0x404040, false);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.vending.earnings"), 8, 113, 0x404040, false);
		context.drawText(textRenderer, playerInventoryTitle, 8, 143, 0x404040, false);
		for (int c = 0; c < 9; c++) {
			Slot slot = handler.slots.get(VendingOwnerScreenHandler.PRICE_START + c);
			ItemStack stack = slot.getStack();
			if (!stack.isEmpty()) {
				context.drawItemInSlot(textRenderer, stack, slot.x, slot.y, String.valueOf(handler.getAmount(c)));
			}
		}
	}
}
