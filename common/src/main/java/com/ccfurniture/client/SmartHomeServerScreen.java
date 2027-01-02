package com.ccfurniture.client;

import com.ccfurniture.platform.ClientPlatform;
import com.ccfurniture.platform.Net;
import com.ccfurniture.screen.SmartHomeServerScreenHandler;
import com.ccfurniture.smarthome.DeviceType;
import com.ccfurniture.smarthome.Scene;
import com.ccfurniture.smarthome.SmartDevices;
import com.ccfurniture.smarthome.SmartHomeNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * The smart home server's settings: devices and rooms, guest access, automations, scenes.
 * Click a name to rename it.
 */
public class SmartHomeServerScreen extends HandledScreen<SmartHomeServerScreenHandler> {
	private static final int W = 256, H = 224;
	private final ButtonWidget[] room = new ButtonWidget[SmartHomeServerScreenHandler.ROWS];
	private final ButtonWidget[] unlink = new ButtonWidget[SmartHomeServerScreenHandler.ROWS];
	private final List<ButtonWidget> fixed = new ArrayList<>();
	private ButtonWidget guests, morning, night, view, newRoom;
	private ButtonWidget save, defaultName, cancel;
	private TextFieldWidget nameField;
	private boolean renaming;
	private int renameKind, renameIndex;

	public SmartHomeServerScreen(SmartHomeServerScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = W;
		this.backgroundHeight = H;
	}

	private ButtonWidget button(Runnable action, int left, int top, int width, int height) {
		return addDrawableChild(ButtonWidget.builder(Text.empty(), b -> action.run())
			.dimensions(x + left, y + top, width, height).build());
	}

	private ButtonWidget button(int id, int left, int top, int width, int height) {
		return button(() -> client.interactionManager.clickButton(handler.syncId, id), left, top, width, height);
	}

	private static String tr(String key, Object... args) { return Text.translatable("gui.cc_furniture." + key, args).getString(); }

	@Override
	protected void init() {
		super.init();
		fixed.clear();
		renaming = false;
		for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
			final int row = r;
			room[r] = button(() -> {
				if (handler.mode() == SmartHomeServerScreenHandler.MODE_ROOMS) openRename(row);
				else client.interactionManager.clickButton(handler.syncId, SmartHomeServerScreenHandler.ROOM + row);
			}, 128, 30 + r * 22, 72, 16);
			unlink[r] = button(SmartHomeServerScreenHandler.UNLINK + r, 204, 30 + r * 22, 42, 16);
		}
		view = button(SmartHomeServerScreenHandler.VIEW, 138, 3, 112, 14);
		newRoom = button(SmartHomeServerScreenHandler.NEW_ROOM, 88, 163, 80, 16);
		newRoom.setMessage(Text.translatable("gui.cc_furniture.home.new_room"));
		fixed.add(button(SmartHomeServerScreenHandler.PREV, 10, 164, 20, 14));
		fixed.get(0).setMessage(Text.literal("<"));
		fixed.add(button(SmartHomeServerScreenHandler.NEXT, 226, 164, 20, 14));
		fixed.get(1).setMessage(Text.literal(">"));
		guests = button(SmartHomeServerScreenHandler.GUESTS, 10, 182, 76, 16);
		morning = button(SmartHomeServerScreenHandler.MORNING, 90, 182, 76, 16);
		night = button(SmartHomeServerScreenHandler.NIGHT, 170, 182, 76, 16);
		fixed.add(guests);
		fixed.add(morning);
		fixed.add(night);
		for (int s = 0; s < Scene.values().length; s++) {
			ButtonWidget b = button(SmartHomeServerScreenHandler.SCENE + s, 10 + s * 80, 202, 76, 16);
			b.setMessage(Text.translatable("gui.cc_furniture.home.run_" + Scene.values()[s].id));
			fixed.add(b);
		}
		// the rename dialog
		nameField = new TextFieldWidget(textRenderer, x + 38, y + 92, 180, 16, Text.empty());
		nameField.setMaxLength(16);
		nameField.setVisible(false);
		addDrawableChild(nameField);
		save = button(this::sendName, 38, 118, 56, 16);
		save.setMessage(Text.translatable("gui.cc_furniture.home.save"));
		defaultName = button(() -> { nameField.setText(""); sendName(); }, 100, 118, 56, 16);
		defaultName.setMessage(Text.translatable("gui.cc_furniture.home.default_name"));
		cancel = button(() -> renaming = false, 162, 118, 56, 16);
		cancel.setMessage(Text.translatable("gui.cc_furniture.home.cancel"));
	}

	private static Text onOff(String key, boolean on) {
		return Text.translatable("gui.cc_furniture.home.toggle", Text.translatable(key),
			Text.translatable(on ? "gui.cc_furniture.home.on" : "gui.cc_furniture.home.off"));
	}

	private void openRename(int row) {
		int m = handler.mode();
		renameKind = m == SmartHomeServerScreenHandler.MODE_WIDGETS ? 2
			: m == SmartHomeServerScreenHandler.MODE_ROOMS ? 3 : 0;
		renameIndex = handler.rowIndex(row) - 1;
		nameField.setText(handler.rowName(row));
		nameField.setFocused(true);
		renaming = true;
	}

	private void sendName() {
		PacketByteBuf buf = Net.newBuf();
		buf.writeInt(renameKind);
		buf.writeInt(renameIndex);
		buf.writeString(nameField.getText(), 64);
		ClientPlatform.sendToServer(SmartHomeNetworking.RENAME, buf);
		renaming = false;
	}

	private String roomName(int room) {
		String custom = handler.customRoomName(room);
		return custom.isEmpty() ? tr("room_" + room) : custom;
	}

	private Text roomButton(int room) { return Text.literal(textRenderer.trimToWidth(roomName(room), 66)); }

	/** What the rules row's device controls, as text. */
	private String targetLabel(int row) {
		int kind = handler.rowField(row, 3);
		if (kind == 0) return tr("home.target_none");
		String name = handler.rowTarget(row);
		if (kind == 1 && name.isEmpty()) {
			DeviceType type = DeviceType.byOrdinal(handler.rowField(row, 5));
			name = Text.translatable(type.langKey()).getString() + (handler.rowNumber(row) > 0 ? " " + handler.rowNumber(row) : "");
		}
		return "-> " + name;
	}

	private static net.minecraft.item.Item widgetIcon(int kind) {
		return switch (kind) {
			case 0 -> net.minecraft.item.Items.LEVER;
			case 1 -> net.minecraft.item.Items.STONE_BUTTON;
			case 2 -> net.minecraft.item.Items.REPEATER;
			default -> net.minecraft.item.Items.JUKEBOX;
		};
	}

	private boolean overName(double mx, double my, int row) {
		int top = y + 28 + row * 22;
		return handler.rowIndex(row) > 0 && mx >= x + 30 && mx < x + 126 && my >= top && my < top + 20;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!renaming && button == 0) {
			for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
				if (overName(mx, my, r)) {
					openRename(r);
					return true;
				}
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (renaming) {
			if (keyCode == 256) { renaming = false; return true; }
			if (keyCode == 257 || keyCode == 335) { sendName(); return true; }
			nameField.keyPressed(keyCode, scanCode, modifiers);
			return true;                                   // typing 'e' must not close the screen
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		if (renaming) return nameField.charTyped(chr, modifiers);
		return super.charTyped(chr, modifiers);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		int mode = handler.mode();
		boolean widgets = mode == SmartHomeServerScreenHandler.MODE_WIDGETS;
		boolean rules = mode == SmartHomeServerScreenHandler.MODE_RULES;
		boolean rooms = mode == SmartHomeServerScreenHandler.MODE_ROOMS;
		String[] viewNames = {"devices", "widgets", "rules", "rooms"};
		view.setMessage(Text.translatable("gui.cc_furniture.home.view", Text.translatable("gui.cc_furniture.home.tab_" + viewNames[Math.max(0, Math.min(viewNames.length - 1, mode))])));
		for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
			boolean present = handler.rowIndex(r) > 0 && !renaming;
			room[r].visible = present;
			unlink[r].visible = present;
			if (present) {
				if (widgets) room[r].setMessage(roomButton(handler.rowRoom(r)));
				else if (rooms) room[r].setMessage(Text.translatable("gui.cc_furniture.home.rename_button"));
				else if (rules) room[r].setMessage(Text.literal(textRenderer.trimToWidth(targetLabel(r), 66)));
				else room[r].setMessage(roomButton(handler.rowRoom(r)));
				unlink[r].setMessage(Text.translatable(widgets ? "gui.cc_furniture.home.remove" : rules ? "gui.cc_furniture.home.clear" : rooms ? (handler.rowRoom(r) >= com.ccfurniture.blockentity.SmartHomeServerBlockEntity.BUILTIN_ROOMS
					? "gui.cc_furniture.home.delete" : "gui.cc_furniture.home.default_name") : "gui.cc_furniture.home.unlink"));
			}
		}
		for (ButtonWidget b : fixed) b.visible = !renaming;
		view.visible = !renaming;
		newRoom.visible = rooms && !renaming;
		boolean freeSlot = false;                            // an added room without a name doesn't exist
		for (int i = com.ccfurniture.blockentity.SmartHomeServerBlockEntity.BUILTIN_ROOMS;
		     i < com.ccfurniture.blockentity.SmartHomeServerBlockEntity.ROOMS; i++) freeSlot |= handler.customRoomName(i).isEmpty();
		newRoom.active = freeSlot;
		save.visible = renaming;
		defaultName.visible = renaming;
		cancel.visible = renaming;
		nameField.setVisible(renaming);
		guests.setMessage(onOff("gui.cc_furniture.home.guests", handler.guests()));
		morning.setMessage(onOff("gui.cc_furniture.home.morning", handler.autoMorning()));
		night.setMessage(onOff("gui.cc_furniture.home.night", handler.autoNight()));
//#if MC < 12002
		renderBackground(context);
//#endif
		super.render(context, mouseX, mouseY, delta);
		if (!renaming) {
			for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
				if (overName(mouseX, mouseY, r)) context.drawTooltip(textRenderer, Text.translatable("gui.cc_furniture.home.click_rename"), mouseX, mouseY);
			}
		}
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		GuiDraw.panel(context, x, y, W, H);
		if (renaming) {
			context.fill(x + 28, y + 66, x + W - 28, y + 146, 0xFF2A2F3A);
			context.fill(x + 29, y + 67, x + W - 29, y + 145, 0xFF12151C);
			return;
		}
		for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
			if (handler.rowIndex(r) <= 0) continue;
			context.fill(x + 8, y + 28 + r * 22, x + W - 8, y + 48 + r * 22, 0xFFA8A8A8);
		}
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		if (renaming) {
			context.drawCenteredTextWithShadow(textRenderer, Text.translatable(renameKind == 3 ? "gui.cc_furniture.home.rename_room" : "gui.cc_furniture.home.rename"),
				W / 2, 74, 0xFFFFFF);
			context.drawText(textRenderer, Text.translatable("gui.cc_furniture.home.rename_hint"), 38, 112 - 2 - 0, 0x8A93A3, false);
			return;
		}
		context.drawText(textRenderer, title, 8, 6, 0x404040, false);
		int mode = handler.mode();
		String subtitle;
		if (mode == SmartHomeServerScreenHandler.MODE_WIDGETS) subtitle = tr("home.widgets_title");
		else if (mode == SmartHomeServerScreenHandler.MODE_RULES) subtitle = tr("home.rules_title");
		else if (mode == SmartHomeServerScreenHandler.MODE_ROOMS) subtitle = tr("home.rooms_title");
		else {
			String home = handler.homeName().isEmpty() ? "" : tr("home.title_of", handler.homeName());
			subtitle = tr("home.devices", handler.total()) + (home.isEmpty() ? "" : "  -  " + home);
		}
		context.drawText(textRenderer, textRenderer.trimToWidth(subtitle, 240), 8, 17, 0x606060, false);
		for (int r = 0; r < SmartHomeServerScreenHandler.ROWS; r++) {
			if (handler.rowIndex(r) <= 0) continue;
			DeviceType type = handler.rowType(r);
			int top = 28 + r * 22;
			if (mode == SmartHomeServerScreenHandler.MODE_ROOMS) {
				context.drawItem(new net.minecraft.item.ItemStack(net.minecraft.item.Items.OAK_DOOR), 11, top + 2);
				context.drawText(textRenderer, textRenderer.trimToWidth(roomName(handler.rowRoom(r)), 94), 30, top + 3, 0x202020, false);
				context.drawText(textRenderer, tr("home.devices", handler.rowCount(r)), 30, top + 11, 0x505050, false);
				continue;
			}
			boolean widget = mode == SmartHomeServerScreenHandler.MODE_WIDGETS;
			context.drawItem(widget ? new net.minecraft.item.ItemStack(widgetIcon(handler.rowField(r, 1))) : handler.rowIcon(r) != 0 ? new net.minecraft.item.ItemStack(net.minecraft.registry.Registries.ITEM.get(handler.rowIcon(r)))
				: SmartDevices.icon(type), 11, top + 2);
			String name = !handler.rowName(r).isEmpty() ? handler.rowName(r)
				: Text.translatable(type.langKey()).getString() + (handler.rowNumber(r) > 0 ? " " + handler.rowNumber(r) : "");
			context.drawText(textRenderer, textRenderer.trimToWidth(name, 94), 30, top + 3, 0x202020, false);
			String state;
			int color;
			if (widget) {
				String[] kinds = {"switch", "button", "slider", "media"};
				int k = Math.max(0, Math.min(3, handler.rowField(r, 1)));
				state = tr("home.widget_" + kinds[k]) + (k == 2 ? " " + handler.rowField(r, 5) : k == 0 || k == 3 ? ", " + tr(handler.rowOn(r) ? "home.on" : "home.off") : "");
				color = 0x505050;
			} else if (type.isDoor()) {
				state = tr(handler.rowOn(r) ? "home.door_open" : type == DeviceType.SMART_DOOR ? "home.door_closed"
					: handler.rowField(r, 5) == 1 ? "home.door_locked" : "home.door_unlocked");
				color = handler.rowOn(r) ? 0x1E7A2E : 0x505050;
			} else if (type == DeviceType.DOORBELL) {
				state = tr(handler.rowOn(r) ? "home.ringing" : "home.doorbell_idle");
				color = handler.rowOn(r) ? 0x1E7A2E : 0x505050;
			} else if (type == DeviceType.SMART_COMPUTER) {
				state = tr("home.computer_device");
				color = handler.rowOn(r) ? 0x1E7A2E : 0x505050;
			} else if (mode == SmartHomeServerScreenHandler.MODE_RULES) {
				boolean on = handler.rowOn(r);
				state = Text.translatable("gui.cc_furniture.home.state_" + (type == DeviceType.MOTION_SENSOR ? "motion_" : type == DeviceType.SMART_BUTTON ? "button_" : "") + (on ? "on" : "off")).getString();
				color = on ? 0x1E7A2E : 0x505050;
			} else {
				boolean on = handler.rowOn(r);
				state = Text.translatable("gui.cc_furniture.home.state_" + (type == DeviceType.SMART_BUTTON ? "button_" : type == DeviceType.MOTION_SENSOR ? "motion_" : type.kind == DeviceType.Kind.MACHINE ? "machine_" : type == DeviceType.BLINDS ? "blinds_" : "") + (on ? "on" : "off")).getString();
				color = on ? 0x1E7A2E : 0x505050;
			}
			context.drawText(textRenderer, textRenderer.trimToWidth(state, 94), 30, top + 11, color, false);
		}
		context.drawCenteredTextWithShadow(textRenderer, (handler.page() + 1) + " / " + handler.pages(), mode == SmartHomeServerScreenHandler.MODE_ROOMS ? 59 : W / 2, 167, 0xFFFFFF);
	}
}
