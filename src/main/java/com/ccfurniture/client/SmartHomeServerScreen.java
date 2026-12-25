package com.ccfurniture.client;

import com.ccfurniture.screen.SmartHomeServerScreenHandler;
import com.ccfurniture.smarthome.DeviceType;
import com.ccfurniture.smarthome.Scene;
import com.ccfurniture.smarthome.SmartDevices;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** The smart home server's settings: devices and rooms, guest access, automations, scenes. */
public class SmartHomeServerScreen extends HandledScreen<SmartHomeServerScreenHandler> {
	private static final int W = 256, H = 224;
	private final ButtonWidget[] room = new ButtonWidget[SmartHomeServerScreenHandler.ROWS];
	private final ButtonWidget[] unlink = new ButtonWidget[SmartHomeServerScreenHandler.ROWS];
	private ButtonWidget guests, morning, night;

	public SmartHomeServerScreen(SmartHomeServerScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = W;
		this.backgroundHeight = H;
	}

	private ButtonWidget button(int id, int left, int top, int width, int height) {
		return addDrawableChild(ButtonWidget.builder(Text.empty(), b -> client.interactionManager.clickButton(handler.syncId, id))
			.dimensions(x + left, y + top, width, height).build());
	}

	@Override
	protected void init() {
		super.init();
		for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
			room[r] = button(SmartHomeServerScreenHandler.ROOM + r, 128, 30 + r * 22, 72, 16);
			unlink[r] = button(SmartHomeServerScreenHandler.UNLINK + r, 204, 30 + r * 22, 42, 16);
			unlink[r].setMessage(Text.translatable("gui.cc_furniture.home.unlink"));
		}
		button(SmartHomeServerScreenHandler.PREV, 10, 164, 20, 14).setMessage(Text.literal("<"));
		button(SmartHomeServerScreenHandler.NEXT, 226, 164, 20, 14).setMessage(Text.literal(">"));
		guests = button(SmartHomeServerScreenHandler.GUESTS, 10, 182, 76, 16);
		morning = button(SmartHomeServerScreenHandler.MORNING, 90, 182, 76, 16);
		night = button(SmartHomeServerScreenHandler.NIGHT, 170, 182, 76, 16);
		for (int s = 0; s < Scene.values().length; s++) {
			button(SmartHomeServerScreenHandler.SCENE + s, 10 + s * 80, 202, 76, 16)
				.setMessage(Text.translatable("gui.cc_furniture.home.run_" + Scene.values()[s].id));
		}
	}

	private static Text onOff(String key, boolean on) {
		return Text.translatable("gui.cc_furniture.home.toggle", Text.translatable(key),
			Text.translatable(on ? "gui.cc_furniture.home.on" : "gui.cc_furniture.home.off"));
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
			boolean present = handler.rowIndex(r) > 0;
			room[r].visible = present;
			unlink[r].visible = present;
			if (present) room[r].setMessage(Text.translatable("gui.cc_furniture.room_" + handler.rowRoom(r)));
		}
		guests.setMessage(onOff("gui.cc_furniture.home.guests", handler.guests()));
		morning.setMessage(onOff("gui.cc_furniture.home.morning", handler.autoMorning()));
		night.setMessage(onOff("gui.cc_furniture.home.night", handler.autoNight()));
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		GuiDraw.panel(context, x, y, W, H);
		for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
			if (handler.rowIndex(r) <= 0) continue;
			context.fill(x + 8, y + 28 + r * 22, x + W - 8, y + 48 + r * 22, 0xFFA8A8A8);
		}
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, 8, 6, 0x404040, false);
		String home = handler.homeName().isEmpty() ? "" : Text.translatable("gui.cc_furniture.home.title_of", handler.homeName()).getString();
		context.drawText(textRenderer, Text.translatable("gui.cc_furniture.home.devices", handler.total()).getString()
			+ (home.isEmpty() ? "" : "  -  " + home), 8, 17, 0x606060, false);
		for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
			if (handler.rowIndex(r) <= 0) continue;
			DeviceType type = handler.rowType(r);
			int top = 28 + r * 22;
			context.drawItem(SmartDevices.icon(type), 11, top + 2);
			String name = !handler.rowName(r).isEmpty() ? handler.rowName(r)
				: Text.translatable(type.langKey()).getString() + (handler.rowNumber(r) > 0 ? " " + handler.rowNumber(r) : "");
			context.drawText(textRenderer, textRenderer.trimToWidth(name, 86), 30, top + 3, 0x202020, false);
			boolean on = handler.rowOn(r);
			String state = Text.translatable("gui.cc_furniture.home.state_" + (type.kind == DeviceType.Kind.MACHINE ? "machine_" : type == DeviceType.BLINDS ? "blinds_" : "") + (on ? "on" : "off")).getString();
			context.drawText(textRenderer, state, 30, top + 11, on ? 0x1E7A2E : 0x505050, false);
		}
		context.drawCenteredTextWithShadow(textRenderer, (handler.page() + 1) + " / " + handler.pages(), W / 2, 167, 0xFFFFFF);
	}
}
