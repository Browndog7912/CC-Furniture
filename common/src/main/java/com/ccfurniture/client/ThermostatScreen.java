package com.ccfurniture.client;

import com.ccfurniture.climate.Climate;
import com.ccfurniture.screen.ThermostatScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

import java.util.Locale;

/** The thermostat as a GUI: white plate, steel bezel, a black screen with the colour-coded temperature. */
public class ThermostatScreen extends HandledScreen<ThermostatScreenHandler> {
	private static final String[] MODE_KEYS = {"off", "cool", "heat", "auto"};
	private final ButtonWidget[] modeButtons = new ButtonWidget[MODE_KEYS.length];

	public ThermostatScreen(ThermostatScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 176;
		this.backgroundHeight = 124;
	}

	@Override
	protected void init() {
		super.init();
		titleX = (backgroundWidth - textRenderer.getWidth(title)) / 2;
		titleY = 6;
		click(Text.literal("-"), ThermostatScreenHandler.LOWER, 12, 76, 34, 20);
		click(Text.literal("+"), ThermostatScreenHandler.RAISE, 130, 76, 34, 20);
		for (int i = 0; i < MODE_KEYS.length; i++) {
			modeButtons[i] = click(Text.translatable("gui.cc_furniture.thermostat." + MODE_KEYS[i]),
				ThermostatScreenHandler.MODE_BASE + i, 12 + i * 39, 100, 34, 18);
		}
	}

	private ButtonWidget click(Text label, int id, int left, int top, int width, int height) {
		return addDrawableChild(ButtonWidget.builder(label, b -> client.interactionManager.clickButton(handler.syncId, id))
			.dimensions(x + left, y + top, width, height).build());
	}

	@Override
	protected void handledScreenTick() {
		super.handledScreenTick();
		for (int i = 0; i < modeButtons.length; i++) modeButtons[i].active = handler.getMode().ordinal() != i;
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		int x1 = x + backgroundWidth;
		int y1 = y + backgroundHeight;
		// white plate
		context.fill(x, y, x1, y1, 0xFFE9E9E9);
		context.fill(x, y, x1, y + 1, 0xFFFFFFFF);
		context.fill(x, y, x + 1, y1, 0xFFFFFFFF);
		context.fill(x, y1 - 1, x1, y1, 0xFF8A8A8A);
		context.fill(x1 - 1, y, x1, y1, 0xFF8A8A8A);
		// steel bezel and black screen
		context.fill(x + 8, y + 17, x1 - 8, y + 72, 0xFF9AA0A6);
		context.fill(x + 10, y + 19, x1 - 10, y + 70, 0xFF05080A);

		int cx = x + backgroundWidth / 2;
		String room = handler.getRoom() + "°C";
		int color = ThermostatRenderer.temperatureColor(handler.getRoom());
		var matrices = context.getMatrices();
		matrices.push();
		matrices.translate(cx, y + 26, 0);
		matrices.scale(3.0f, 3.0f, 1.0f);
		context.drawText(textRenderer, room, -textRenderer.getWidth(room) / 2, 0, 0xFF000000 | color, false);
		matrices.pop();

		String mode = Text.translatable("message.cc_furniture.thermostat_mode_" + handler.getMode().id())
			.getString().toUpperCase(Locale.ROOT);
		String set = Text.translatable("gui.cc_furniture.thermostat.set", handler.getTarget()).getString() + "  " + mode;
		context.drawText(textRenderer, set, cx - textRenderer.getWidth(set) / 2, y + 54, 0xB0E8FF, false);
		String units = Text.translatable("gui.cc_furniture.thermostat.units", handler.getUnits()).getString();
		context.drawText(textRenderer, units, cx - textRenderer.getWidth(units) / 2, y + 62, 0x7F8C93, false);

		// target between the - and + buttons
		String target = handler.getTarget() + "°C";
		context.drawText(textRenderer, target, cx - textRenderer.getWidth(target) / 2, y + 82, 0x404040, false);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, titleX, titleY, 0x404040, false);
	}

//#if MC < 12002
	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		renderBackground(context);
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}
//#endif
}
