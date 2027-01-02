package com.ccfurniture.client;

import com.ccfurniture.util.Compat;
import com.ccfurniture.screen.Machine;
import com.ccfurniture.screen.MachineKind;
import com.ccfurniture.screen.MachineScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Locale;

/** Machine GUI: slots on the left; Start button, progress bar, water and status on the right. */
public class MachineScreen extends HandledScreen<MachineScreenHandler> {
	private static final int PANEL_X = 114;
	private static final int PANEL_WIDTH = 54;
	private ButtonWidget start;

	public MachineScreen(MachineScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
	}

	@Override
	protected void init() {
		super.init();
		start = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cc_furniture.machine.start"),
				b -> client.interactionManager.clickButton(handler.syncId, MachineScreenHandler.START))
			.dimensions(x + PANEL_X, y + 18, PANEL_WIDTH, 18).build());
		start.active = handler.getStatus() == Machine.Status.READY;
	}

	@Override
	protected void handledScreenTick() {
		start.active = handler.getStatus() == Machine.Status.READY;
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
		String name = handler.kind.name().toLowerCase(Locale.ROOT);
		context.drawTexture(Compat.id("cc_furniture", "textures/gui/machine_" + name + ".png"),
			x, y, 0, 0, backgroundWidth, backgroundHeight);
		// progress bar
		context.fill(x + PANEL_X, y + 40, x + PANEL_X + PANEL_WIDTH, y + 45, 0xFF555555);
		if (handler.getStatus() == Machine.Status.RUNNING) {
			int filled = Math.min(PANEL_WIDTH, handler.getProgress() * PANEL_WIDTH / handler.kind.cycleTicks);
			context.fill(x + PANEL_X, y + 40, x + PANEL_X + filled, y + 45, 0xFF3FA34D);
		}
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, titleX, titleY, 0x404040, false);
		context.drawText(textRenderer, playerInventoryTitle, 8, 73, 0x404040, false);
		if (handler.kind.maxWater > 0) {
			context.drawText(textRenderer, Text.translatable("gui.cc_furniture.machine.water",
				handler.getWater(), handler.kind.maxWater), PANEL_X, 50, 0x404040, false);
		}
		String status = handler.getStatus().name().toLowerCase(Locale.ROOT);
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.machine." + status), PANEL_X, 61, 0x404040, false);
		if (handler.kind == MachineKind.WAFFLE_MAKER) {
			String[] rows = {"wheat_row", "eggs_row"};
			for (int i = 0; i < rows.length; i++) {
				context.drawText(textRenderer, Text.translatable("gui.cc_furniture.machine." + rows[i]), 8,
					handler.kind.slots[i * 2][1] + 5, 0x404040, false);
			}
		}
		if (handler.kind == MachineKind.COFFEE_MAKER) {
			String[] labels = {"water_slot", "beans_slot", "cups_slot"};
			for (int i = 0; i < labels.length; i++) {
				Text label = Text.translatable("gui.cc_furniture.machine." + labels[i]);
				context.drawText(textRenderer, label, handler.kind.slots[i][0] + 8 - textRenderer.getWidth(label) / 2,
					23, 0x404040, false);
			}
		}
	}
}
