package com.ccfurniture.client;

import com.ccfurniture.platform.ClientPlatform;
import com.ccfurniture.platform.Net;
import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.climate.Climate;
import com.ccfurniture.smarthome.SmartHomeNetworking;
import com.ccfurniture.smarthome.Wallpapers;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.network.PacketByteBuf;
import java.util.ArrayList;
import java.util.List;
import com.ccfurniture.screen.HomeViewScreenHandler;
import com.ccfurniture.smarthome.DeviceType;
import com.ccfurniture.smarthome.Scene;
import com.ccfurniture.smarthome.SmartDevices;
import com.ccfurniture.util.Calculator;
import com.ccfurniture.util.ClockFaces;
import com.ccfurniture.util.ClockTime;
import com.ccfurniture.util.HomeApps;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** The home view: a dark touch screen with the time, room tabs, device tiles and scenes. */
public class HomeViewScreen extends HandledScreen<HomeViewScreenHandler> {
	private static final int W = 300, H = 190;
	private static final int BG = 0xFF12151C, EDGE = 0xFF3A4150, TILE_OFF = 0xCC2A2F3A, TILE_OFF_HOVER = 0xE0353B48;
	private static final int TILE_ON = 0xFFF5D77A, TILE_ON_HOVER = 0xFFFFE394, PILL = 0xCC262B35, PILL_ON = 0xFFFFFFFF;
	private static final int TEXT = 0xFFE8ECF2, DIM = 0xFF8A93A3, DARK = 0xFF1A1D24;
	private static final int TILE_W = 66, TILE_H = 46;

	private enum Mode { NONE, SETTINGS, THERMO, RENAME, SLIDER, MEDIA, APPS, CLOCK, CALC, TIMER, NOTES, NOTE_EDIT }

	private record Btn(int x, int y, int w, int h, String label, boolean selected, int swatch, Runnable action) {}

	private static final int BTN = 0xFF2F3644, BTN_HOVER = 0xFF404858;
	private Mode mode = Mode.NONE;
	/** Rearranging tiles: pick one up, then click the one to swap it with. */
	private boolean editing;
	/** The first room tab shown when they don't all fit. */
	private int tabScroll;
	/** The line under the tiles (hints, view-only note); drawn last so no tile covers it. */
	private String info = "";
	private int targetIndex = -1;
	private TextFieldWidget nameField;
	private int noteIndex;
	private final Calculator calc = new Calculator();
	/** Flip clock animation: what each card showed last, and when it last changed. */
	private final String[] flipShown = new String[4];
	private final long[] flipAt = new long[4];

	public HomeViewScreen(HomeViewScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = W;
		this.backgroundHeight = H;
	}

	private static int tileX(int t) { return 12 + (t % 4) * (TILE_W + 6); }
	private static int tileY(int t) { return 58 + (t / 4) * (TILE_H + 4); }

	private boolean in(double mx, double my, int rx, int ry, int w, int h) {
		return mx >= x + rx && mx < x + rx + w && my >= y + ry && my < y + ry + h;
	}

	private String roomName(int room) {
		String custom = handler.customRoomName(room);
		return custom.isEmpty() ? Text.translatable("gui.cc_furniture.room_" + room).getString() : custom;
	}

	private int tabWidth(String name) { return (int) (textRenderer.getWidth(name) * 0.85f) + 12; }

	/** The room tabs: "All" and every room that has a tile. Scrolls with arrows if they don't fit. */
	private TabStrip.Layout tabs() {
		List<Integer> rooms = new ArrayList<>();
		for (int r = 0; r < SmartHomeServerBlockEntity.ROOMS; r++) if (handler.roomHasDevices(r)) rooms.add(r);
		int[] widths = new int[rooms.size()];
		for (int i = 0; i < widths.length; i++) widths[i] = tabWidth(roomName(rooms.get(i)));
		TabStrip.Layout layout = TabStrip.layout(tabWidth(tr("home.all")), widths, tabScroll, 12, W - 12);
		tabScroll = layout.scroll();
		List<TabStrip.Tab> tabs = new ArrayList<>();
		for (TabStrip.Tab t : layout.tabs()) {
			tabs.add(new TabStrip.Tab(t.item() < 0 ? -1 : rooms.get(t.item()), t.left(), t.width()));
		}
		return new TabStrip.Layout(tabs, layout.scroll(), layout.maxScroll(), layout.leftArrow(), layout.rightArrow());
	}

//#if MC >= 12002
	@Override
	public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
//#else
	@Override
	public boolean mouseScrolled(double mx, double my, double vertical) {
		double horizontal = 0;
//#endif
		if (mode == Mode.NONE && handler.linked() && in(mx, my, 12, 36, W - 24, 14)) {
			double amount = vertical != 0 ? vertical : horizontal;
			if (amount != 0) tabScroll += amount > 0 ? -1 : 1;    // tabs() keeps it in range
			return true;
		}
//#if MC >= 12002
		return super.mouseScrolled(mx, my, horizontal, vertical);
//#else
		return super.mouseScrolled(mx, my, vertical);
//#endif
	}

	private int tileOfDevice(int deviceIndex) {
		for (int t = 0; t < HomeViewScreenHandler.TILES; t++) if (handler.tileKind(t) == HomeViewScreenHandler.K_DEVICE && handler.tileIndex(t) - 1 == deviceIndex) return t;
		return -1;
	}

	/** The tile of the computer-made widget k, or -1. */
	private int tileOfWidget(int k) {
		for (int t = 0; t < HomeViewScreenHandler.TILES; t++) {
			if (handler.tileKind(t) >= HomeViewScreenHandler.K_SWITCH && handler.tileKind(t) <= HomeViewScreenHandler.K_MEDIA
				&& handler.tileIndex(t) - 1 == k) return t;
		}
		return -1;
	}

	private String tileLabel(int t) {
		if (handler.tileKind(t) != HomeViewScreenHandler.K_DEVICE) return handler.tileName(t);
		String custom = handler.tileName(t);
		if (!custom.isEmpty()) return custom;
		String name = Text.translatable(handler.tileType(t).langKey()).getString();
		return handler.tileNumber(t) > 0 ? name + " " + handler.tileNumber(t) : name;
	}

	private static String tr(String key, Object... args) { return Text.translatable("gui.cc_furniture." + key, args).getString(); }

	/** The apps use a big panel. */
	private boolean appPanel() { return mode == Mode.APPS || mode == Mode.CLOCK || mode == Mode.CALC || mode == Mode.TIMER || mode == Mode.NOTES; }

	private int panelW() { return appPanel() ? 280 : mode == Mode.SETTINGS ? 220 : 200; }
	private int panelH() {
		if (appPanel()) return 174;
		return switch (mode) { case SETTINGS -> 172; case THERMO -> 124; case SLIDER -> 100; case MEDIA -> 118; default -> 84; };
	}
	private int px() { return (W - panelW()) / 2; }
	private int py() { return (H - panelH()) / 2; }

	private void openRename(int t) {
		targetIndex = (handler.tileIndex(t) - 1) % HomeViewScreenHandler.DEVICE_WIDGET;
		nameField = new TextFieldWidget(textRenderer, 0, 0, 180, 16, Text.empty());
		nameField.setMaxLength(SmartHomeServerBlockEntity.MAX_DEVICE_NAME);
		nameField.setText(handler.tileName(t));
		nameField.setFocused(true);
		mode = Mode.RENAME;
	}

	private void sendName(String text) {
		PacketByteBuf buf = Net.newBuf();
		buf.writeInt(0);
		buf.writeInt(targetIndex);
		buf.writeString(text, 64);
		ClientPlatform.sendToServer(SmartHomeNetworking.RENAME, buf);
		mode = Mode.NONE;
	}

	private void openNote(int i) {
		noteIndex = i;
		nameField = new TextFieldWidget(textRenderer, 0, 0, 180, 16, Text.empty());
		nameField.setMaxLength(HomeApps.NOTE_LEN);
		nameField.setText(handler.note(i));
		nameField.setFocused(true);
		mode = Mode.NOTE_EDIT;
	}

	private void sendNote(String text) {
		PacketByteBuf buf = Net.newBuf();
		buf.writeInt(4);
		buf.writeInt(noteIndex);
		buf.writeString(text, 64);
		ClientPlatform.sendToServer(SmartHomeNetworking.RENAME, buf);
		mode = Mode.NOTES;
	}

	private void app(int action) { click(HomeViewScreenHandler.APP + action); }

	private static final String CALC_KEYS = "C<%/789*456-123+n0.=";

	private void appButtons(List<Btn> l, int ox, int oy) {
		switch (mode) {
			case APPS -> {
				Mode[] apps = {Mode.CLOCK, Mode.CALC, Mode.TIMER, Mode.NOTES};
				for (int i = 0; i < apps.length; i++) {
					final Mode target = apps[i];
					l.add(new Btn(ox + 10 + i * 53, oy + 48, 48, 62, "", false, -1, () -> mode = target));
				}
				l.add(new Btn(ox + 10 + 4 * 53, oy + 48, 48, 62, "", false, -1, () -> click(HomeViewScreenHandler.CAMERAS)));
				l.add(new Btn(ox + 100, oy + 154, 80, 14, tr("home.close"), false, -1, () -> mode = Mode.NONE));
				return;
			}
			case CLOCK -> {
				String[] ids = {"digital", "analog", "flip", "weather"};
				for (int i = 0; i < HomeApps.FACES; i++) {
					final int n = i;
					l.add(new Btn(ox + 10 + i * 66, oy + 133, 62, 16, tr("home.face_" + ids[i]), handler.face() == i, -1,
						() -> click(HomeViewScreenHandler.FACE + n)));
				}
			}
			case CALC -> {
				for (int i = 0; i < CALC_KEYS.length(); i++) {
					final char key = CALC_KEYS.charAt(i);
					String label = switch (key) {
						case '<' -> "<-";
						case '/' -> "\u00F7";
						case '*' -> "\u00D7";
						case 'n' -> "+/-";
						default -> String.valueOf(key);
					};
					l.add(new Btn(ox + 69 + (i % 4) * 36, oy + 48 + (i / 4) * 22, 34, 20, label, calc.operator() == key, -1, () -> calc.press(key)));
				}
				l.add(new Btn(ox + 8, oy + 154, 50, 14, tr("home.back"), false, -1, () -> mode = Mode.APPS));
				return;
			}
			case TIMER -> {
				String[] timer = {"-1m", "+1m", "-10s", "+10s"};
				String[] alarm = {"-1h", "+1h", "-1m", "+1m"};
				for (int i = 0; i < 4; i++) {
					final int n = i;
					l.add(new Btn(ox + 8 + i * 32, oy + 64, 30, 16, timer[i], false, -1, () -> app(HomeViewScreenHandler.A_MINUTE_DOWN + n)));
					l.add(new Btn(ox + 146 + i * 32, oy + 64, 30, 16, alarm[i], false, -1, () -> app(HomeViewScreenHandler.A_ALARM_HOUR_DOWN + n)));
				}
				boolean running = handler.timerState() == HomeApps.RUNNING;
				l.add(new Btn(ox + 8, oy + 84, 62, 16, tr(running ? "home.pause" : "home.start"), running, -1, () -> app(HomeViewScreenHandler.A_START)));
				l.add(new Btn(ox + 72, oy + 84, 62, 16, tr("home.reset"), false, -1, () -> app(HomeViewScreenHandler.A_RESET)));
				l.add(new Btn(ox + 146, oy + 84, 126, 16, tr(handler.alarmOn() ? "home.alarm_on" : "home.alarm_off"), handler.alarmOn(), -1,
					() -> app(HomeViewScreenHandler.A_ALARM_TOGGLE)));
				if (handler.ringing() != HomeApps.RING_NONE) {
					l.add(new Btn(ox + 90, oy + 120, 100, 22, tr("home.stop"), flash(), -1, () -> app(HomeViewScreenHandler.A_STOP)));
				}
			}
			case NOTES -> {
				for (int i = 0; i < HomeApps.NOTES; i++) {
					final int n = i;
					l.add(new Btn(ox + 8, oy + 20 + i * 16, 246, 15, "", false, -1, () -> openNote(n)));
					if (!handler.note(i).isEmpty()) {
						l.add(new Btn(ox + 256, oy + 20 + i * 16, 16, 15, "x", false, -1, () -> click(HomeViewScreenHandler.NOTE_DELETE + n)));
					}
				}
			}
			default -> { return; }
		}
		l.add(new Btn(ox + 100, oy + 154, 80, 14, tr("home.back"), false, -1, () -> mode = Mode.APPS));
	}

	/** True half of the time, for things that blink. */
	private static boolean flash() { return System.currentTimeMillis() / 400 % 2 == 0; }

	/** The buttons of the open dialog, relative to the screen's top left corner. */
	private List<Btn> overlayButtons() {
		List<Btn> l = new ArrayList<>();
		int ox = px(), oy = py();
		switch (mode) {
			case APPS, CLOCK, CALC, TIMER, NOTES -> appButtons(l, ox, oy);
			case NOTE_EDIT -> {
				l.add(new Btn(ox + 10, oy + 60, 58, 16, tr("home.save"), false, -1, () -> sendNote(nameField.getText())));
				l.add(new Btn(ox + 71, oy + 60, 58, 16, tr("home.clear"), false, -1, () -> sendNote("")));
				l.add(new Btn(ox + 132, oy + 60, 58, 16, tr("home.cancel"), false, -1, () -> mode = Mode.NOTES));
			}
			case SETTINGS -> {
				l.add(new Btn(ox + 72, oy + 24, 68, 16, tr("home.time_game"), !handler.timeServer(), -1, () -> click(HomeViewScreenHandler.TIME_GAME)));
				l.add(new Btn(ox + 144, oy + 24, 68, 16, tr("home.time_server"), handler.timeServer(), -1, () -> click(HomeViewScreenHandler.TIME_SERVER)));
				l.add(new Btn(ox + 72, oy + 46, 68, 16, tr("home.format_12"), !handler.twentyFour(), -1, () -> click(HomeViewScreenHandler.FORMAT_12)));
				l.add(new Btn(ox + 144, oy + 46, 68, 16, tr("home.format_24"), handler.twentyFour(), -1, () -> click(HomeViewScreenHandler.FORMAT_24)));
				l.add(new Btn(ox + 72, oy + 68, 68, 16, tr("home.clock_widget"), handler.showClock(), -1, () -> click(HomeViewScreenHandler.SHOW_CLOCK)));
				l.add(new Btn(ox + 144, oy + 68, 68, 16, tr("home.weather_widget"), handler.showWeather(), -1, () -> click(HomeViewScreenHandler.SHOW_WEATHER)));
				for (int w = 0; w < Wallpapers.COUNT; w++) {
					final int n = w;
					l.add(new Btn(ox + 8 + (w % 4) * 53, oy + 106 + (w / 4) * 24, 49, 20, "", handler.wallpaper() == w, w,
						() -> click(HomeViewScreenHandler.WALLPAPER + n)));
				}
				l.add(new Btn(ox + panelW() / 2 - 40, oy + panelH() - 22, 80, 16, tr("home.done"), false, -1, () -> mode = Mode.NONE));
			}
			case THERMO -> {
				int base = HomeViewScreenHandler.THERMOSTAT + targetIndex * 8;
				int tt = tileOfDevice(targetIndex);
				int current = tt < 0 ? 0 : Math.max(0, handler.tileExtra(tt) % 10) % Climate.Mode.values().length;
				l.add(new Btn(ox + 22, oy + 36, 26, 22, "-", false, -1, () -> click(base + HomeViewScreenHandler.T_DOWN)));
				l.add(new Btn(ox + panelW() - 48, oy + 36, 26, 22, "+", false, -1, () -> click(base + HomeViewScreenHandler.T_UP)));
				String[] ids = {"off", "cool", "heat", "auto"};
				for (int m = 0; m < 4; m++) {
					final int n = m;
					l.add(new Btn(ox + 10 + m * 46, oy + 76, 42, 16, tr("thermostat." + ids[m]), current == m, -1,
						() -> click(base + HomeViewScreenHandler.T_MODE + n)));
				}
				l.add(new Btn(ox + panelW() / 2 - 30, oy + panelH() - 22, 60, 16, tr("home.done"), false, -1, () -> mode = Mode.NONE));
			}
			case SLIDER -> {
				int k = targetIndex;
				l.add(new Btn(ox + 14, oy + 22, 26, 22, "-", false, -1, () -> click(HomeViewScreenHandler.widgetButton(k, 3))));
				l.add(new Btn(ox + panelW() - 40, oy + 22, 26, 22, "+", false, -1, () -> click(HomeViewScreenHandler.widgetButton(k, 4))));
				l.add(new Btn(ox + panelW() / 2 - 30, oy + panelH() - 22, 60, 16, tr("home.done"), false, -1, () -> mode = Mode.NONE));
			}
			case MEDIA -> {
				int k = targetIndex;
				int tw = tileOfWidget(targetIndex);
				boolean playing = tw >= 0 && handler.tileOn(tw);
				l.add(new Btn(ox + 30, oy + 52, 36, 18, "|<", false, -1, () -> click(HomeViewScreenHandler.widgetButton(k, 1))));
				l.add(new Btn(ox + 82, oy + 52, 36, 18, playing ? "||" : ">", playing, -1, () -> click(HomeViewScreenHandler.widgetButton(k, 0))));
				l.add(new Btn(ox + 134, oy + 52, 36, 18, ">|", false, -1, () -> click(HomeViewScreenHandler.widgetButton(k, 2))));
				l.add(new Btn(ox + 48, oy + 76, 24, 16, "-", false, -1, () -> click(HomeViewScreenHandler.widgetButton(k, 3))));
				l.add(new Btn(ox + 128, oy + 76, 24, 16, "+", false, -1, () -> click(HomeViewScreenHandler.widgetButton(k, 4))));
				l.add(new Btn(ox + panelW() / 2 - 30, oy + panelH() - 20, 60, 16, tr("home.done"), false, -1, () -> mode = Mode.NONE));
			}
			case RENAME -> {
				l.add(new Btn(ox + 10, oy + 60, 58, 16, tr("home.save"), false, -1, () -> sendName(nameField.getText())));
				l.add(new Btn(ox + 71, oy + 60, 58, 16, tr("home.default_name"), false, -1, () -> sendName("")));
				l.add(new Btn(ox + 132, oy + 60, 58, 16, tr("home.cancel"), false, -1, () -> mode = Mode.NONE));
			}
			default -> {}
		}
		return l;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0 && button != 1) return true;
		if (mode != Mode.NONE) {
			if (button == 0) {
				for (Btn b : overlayButtons()) {
					if (in(mx, my, b.x, b.y, b.w, b.h)) {
						b.action.run();
						return true;
					}
				}
				if (mode == Mode.SLIDER && in(mx, my, px() + 12, py() + 54, 176, 12)) {
					int pos = (int) Math.round((mx - x - px() - 14) / 172.0 * 20);
					click(HomeViewScreenHandler.sliderButton(targetIndex, Math.max(0, Math.min(20, pos))));
					return true;
				}
				if (mode == Mode.RENAME || mode == Mode.NOTE_EDIT) nameField.mouseClicked(mx, my, button);
				else if (!in(mx, my, px(), py(), panelW(), panelH())) mode = Mode.NONE;
			}
			return true;
		}
		if (in(mx, my, W - 24, 6, 14, 14)) {
			if (button == 0) mode = Mode.SETTINGS;
			return true;
		}
		if (in(mx, my, W - 60, 6, 14, 14)) {
			if (button == 0) mode = handler.ringing() != HomeApps.RING_NONE ? Mode.TIMER : Mode.APPS;
			return true;
		}
		if (!handler.linked()) return true;
		if (in(mx, my, W - 42, 6, 14, 14)) {
			if (button == 0) {
				editing = !editing;
				click(editing ? HomeViewScreenHandler.EDIT_ON : HomeViewScreenHandler.EDIT_OFF);
				if (!editing && handler.carrying()) click(HomeViewScreenHandler.CANCEL_MOVE);
			}
			return true;
		}
		if (handler.doorbellRinging() && in(mx, my, 12, 36, W - 24, 14)) {   // the banner covers the room tabs
			if (button == 0) click(HomeViewScreenHandler.DOORBELL_VIEW);
			return true;
		}
		TabStrip.Layout strip = tabs();
		if (strip.scrolls()) {
			if (in(mx, my, strip.leftArrow(), 36, TabStrip.ARROW, 14)) {
				if (button == 0) tabScroll--;
				return true;
			}
			if (in(mx, my, strip.rightArrow(), 36, TabStrip.ARROW, 14)) {
				if (button == 0) tabScroll++;
				return true;
			}
		}
		for (TabStrip.Tab tab : strip.tabs()) {
			if (in(mx, my, tab.left(), 36, tab.width(), 14)) {
				click(HomeViewScreenHandler.ROOM + tab.item() + 1);
				return true;
			}
		}
		for (int t = 0; t < HomeViewScreenHandler.TILES; t++) {
			if (handler.tileIndex(t) > 0 && in(mx, my, tileX(t), tileY(t), TILE_W, TILE_H)) {
				int kind = handler.tileKind(t);
				int idx = handler.tileIndex(t) - 1;
				if (editing) {
					if (button != 0) return true;
					if (canHide(t) && in(mx, my, tileX(t) + TILE_W - HIDE_W - 1, tileY(t) + 1, HIDE_W, HIDE_H)) {
						click(HomeViewScreenHandler.HIDE + t);
					} else if (!handler.carrying()) click(HomeViewScreenHandler.PICK + t);
					else if (handler.pickedTile() == t) click(HomeViewScreenHandler.CANCEL_MOVE);
					else click(HomeViewScreenHandler.DROP + t);
					return true;
				}
				if (idx >= HomeViewScreenHandler.DEVICE_WIDGET && button == 0 && in(mx, my, tileX(t) + TILE_W - 14, tileY(t) + 18, 12, 12)) {
					openRename(t);
					return true;
				}
				if (kind == HomeViewScreenHandler.K_DEVICE) {
					if (button == 0 && in(mx, my, tileX(t) + TILE_W - 14, tileY(t) + 18, 12, 12)) {
						openRename(t);
					} else if (handler.tileType(t) == DeviceType.SMART_CAMERA && button == 0) {
						click(HomeViewScreenHandler.CAMERA + t);       // right-click falls through: on / off
					} else if (handler.tileType(t) == DeviceType.DOORBELL) {
						if (button == 0) click(HomeViewScreenHandler.CAMERA + t);
					} else if (handler.tileType(t) == DeviceType.LOCKED_SMART_DOOR && button == 0) {
						click(HomeViewScreenHandler.LOCK + t);         // right-click falls through: open / close
					} else if (handler.tileType(t) == DeviceType.SMART_DIMMER && button == 1) {
						click(HomeViewScreenHandler.BRIGHTNESS + t);
					} else if (handler.tileType(t).isSmartLight() && (hasShiftDown() || button == 1)) {
						click((hasShiftDown() ? HomeViewScreenHandler.COLOR : HomeViewScreenHandler.BRIGHTNESS) + t);
					} else if (handler.tileType(t) == DeviceType.THERMOSTAT && button == 0) {
						targetIndex = idx;
						mode = Mode.THERMO;
					} else {
						click(t);
					}
				} else if (kind == HomeViewScreenHandler.K_SWITCH || kind == HomeViewScreenHandler.K_BUTTON) {
					if (button == 0) click(t);
				} else if (kind == HomeViewScreenHandler.K_MEDIA && button == 1) {
					click(t);                                     // right-click: play / pause
				} else if (kind == HomeViewScreenHandler.K_SLIDER || kind == HomeViewScreenHandler.K_MEDIA) {
					click(HomeViewScreenHandler.focusButton(idx));
					targetIndex = idx;
					mode = kind == HomeViewScreenHandler.K_SLIDER ? Mode.SLIDER : Mode.MEDIA;
				}
				return true;
			}
		}
		if (button != 0) return true;
		if (editing) {
			if (in(mx, my, 12, 166, 72, 16)) { if (handler.carrying()) click(HomeViewScreenHandler.MOVE_END); return true; }
			if (in(mx, my, 88, 166, 72, 16)) { if (handler.carrying()) click(HomeViewScreenHandler.CANCEL_MOVE); return true; }
		}
		for (int s = 0; !editing && s < Scene.values().length; s++) {
			if (in(mx, my, 12 + s * 76, 166, 72, 16)) {
				click(HomeViewScreenHandler.SCENE + s);
				return true;
			}
		}
		if (in(mx, my, 246, 166, 18, 16)) { click(HomeViewScreenHandler.PREV); return true; }
		if (in(mx, my, 270, 166, 18, 16)) { click(HomeViewScreenHandler.NEXT); return true; }
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (mode != Mode.NONE) {
			if (keyCode == 256) {                                                        // escape goes back a step
				mode = mode == Mode.NOTE_EDIT ? Mode.NOTES : appPanel() && mode != Mode.APPS ? Mode.APPS : Mode.NONE;
				return true;
			}
			if (mode == Mode.CALC) {
				if (keyCode == 257 || keyCode == 335) calc.press('=');
				else if (keyCode == 259) calc.press('<');
				else if (keyCode == 261) calc.press('C');
				return true;                                                              // typed characters arrive in charTyped
			}
			if (mode == Mode.NOTE_EDIT) {
				if (keyCode == 257 || keyCode == 335) sendNote(nameField.getText());
				else nameField.keyPressed(keyCode, scanCode, modifiers);
				return true;
			}
			if (mode == Mode.RENAME) {
				if (keyCode == 257 || keyCode == 335) { sendName(nameField.getText()); return true; }  // enter
				nameField.keyPressed(keyCode, scanCode, modifiers);
				return true;                                                              // 'e' must not close the screen
			}
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		if (mode == Mode.RENAME || mode == Mode.NOTE_EDIT) return nameField.charTyped(chr, modifiers);
		if (mode == Mode.CALC) {
			char key = chr == ',' ? '.' : chr == 'x' ? '*' : chr == 'c' ? 'C' : chr;
			if ("0123456789.+-*/=%C".indexOf(key) >= 0) calc.press(key);
			return true;
		}
		return super.charTyped(chr, modifiers);
	}

	private void click(int id) { Clicks.send(handler.syncId, id); }

	@Override
	public boolean mouseReleased(double mx, double my, int button) { return false; }

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) { return false; }

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {}

	private void textL(DrawContext c, String s, float lx, float ty, float scale, int color) {
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(lx, ty, 0);
		m.scale(scale, scale, 1);
		c.drawText(textRenderer, s, 0, 0, color, false);
		m.pop();
	}

	private void textC(DrawContext c, String s, float cx, float ty, float scale, float maxWidth, int color) {
		float w = textRenderer.getWidth(s) * scale;
		if (w > maxWidth) scale *= maxWidth / w;
		textL(c, s, cx - textRenderer.getWidth(s) * scale / 2f, ty, scale, color);
	}

	private void button(DrawContext c, Btn b, int mx, int my) {
		boolean hover = in(mx, my, b.x, b.y, b.w, b.h);
		if (b.swatch >= 0) {
			c.fill(x + b.x - (b.selected ? 2 : 0), y + b.y - (b.selected ? 2 : 0), x + b.x + b.w + (b.selected ? 2 : 0),
				y + b.y + b.h + (b.selected ? 2 : 0), b.selected ? 0xFFFFFFFF : hover ? 0xFF9AA3B5 : 0xFF000000);
			c.fillGradient(x + b.x, y + b.y, x + b.x + b.w, y + b.y + b.h,
				0xFF000000 | Wallpapers.top(b.swatch), 0xFF000000 | Wallpapers.bottom(b.swatch));
			return;
		}
		c.fill(x + b.x, y + b.y, x + b.x + b.w, y + b.y + b.h, b.selected ? TILE_ON : hover ? BTN_HOVER : BTN);
		textC(c, b.label, x + b.x + b.w / 2f, y + b.y + (b.h - 8) / 2f + (b.h > 18 ? 1 : 0), b.h > 18 ? 1.4f : 0.9f, b.w - 4,
			b.selected ? DARK : TEXT);
	}

	private void drawOverlay(DrawContext c, int mx, int my, float delta) {
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(0, 0, 400);
		c.fill(x, y, x + W, y + H, 0xAA000000);
		int ox = px(), oy = py(), pw = panelW(), ph = panelH();
		c.fill(x + ox - 1, y + oy - 1, x + ox + pw + 1, y + oy + ph + 1, EDGE);
		c.fill(x + ox, y + oy, x + ox + pw, y + oy + ph, BG);
		float cx = x + ox + pw / 2f;
		switch (mode) {
			case SETTINGS -> {
				textC(c, tr("home.settings"), cx, y + oy + 7, 1.1f, pw - 20, TEXT);
				textL(c, tr("home.time_source"), x + ox + 10, y + oy + 28, 0.9f, DIM);
				textL(c, tr("home.time_format"), x + ox + 10, y + oy + 50, 0.9f, DIM);
				textL(c, tr("home.widgets"), x + ox + 10, y + oy + 72, 0.9f, DIM);
				textL(c, tr("home.wallpaper") + ": " + Text.translatable(Wallpapers.langKey(handler.wallpaper())).getString(),
					x + ox + 10, y + oy + 92, 0.9f, DIM);
			}
			case THERMO -> {
				int t = tileOfDevice(targetIndex);
				if (t < 0) { mode = Mode.NONE; break; }
				int extra = handler.tileExtra(t);
				int target = extra / 10, cur = extra % 10;
				int color = cur == 1 ? 0xFF6FB8FF : cur == 2 ? 0xFFFF8A5C : cur == 3 ? 0xFF8FE08F : DIM;
				textC(c, tileLabel(t), cx, y + oy + 7, 1.1f, pw - 20, TEXT);
				if (handler.tileDetail(t) > -100) {
					textC(c, tr("home.room_temp", handler.tileDetail(t)), cx, y + oy + 21, 0.85f, pw - 20, DIM);
				}
				textC(c, target + "\u00B0C", cx, y + oy + 38, 2.4f, 90, color);
				textC(c, tr("home.target"), cx, y + oy + 62, 0.8f, 90, DIM);
				textL(c, tr("home.mode"), x + ox + 10, y + oy + 66, 0.8f, DIM);
			}
			case SLIDER -> {
				int t = tileOfWidget(targetIndex);
				if (t < 0) { mode = Mode.NONE; break; }
				int min = handler.tileExtra(t), max = handler.tileExtra2(t), value = handler.tileDetail(t);
				textC(c, tileLabel(t), cx, y + oy + 7, 1.1f, pw - 20, TEXT);
				textC(c, value + " " + handler.tileUnit(t), cx, y + oy + 27, 1.6f, 100, TEXT);
				int bx = x + ox + 14, by = y + oy + 56, bw = 172;
				c.fill(bx, by + 2, bx + bw, by + 8, 0xFF555D6C);
				int fillW = max > min ? Math.round(bw * (value - min) / (float) (max - min)) : 0;
				c.fill(bx, by + 2, bx + fillW, by + 8, TILE_ON);
				c.fill(bx + Math.max(0, Math.min(bw - 4, fillW - 2)), by, bx + Math.max(0, Math.min(bw - 4, fillW - 2)) + 4, by + 10, 0xFFFFFFFF);
				textL(c, String.valueOf(min), bx, by + 12, 0.7f, DIM);
				String maxText = String.valueOf(max);
				textL(c, maxText, bx + bw - textRenderer.getWidth(maxText) * 0.7f, by + 12, 0.7f, DIM);
			}
			case MEDIA -> {
				int t = tileOfWidget(targetIndex);
				if (t < 0) { mode = Mode.NONE; break; }
				boolean fresh = handler.focusWidget() == targetIndex;
				String title = fresh ? handler.focusTitle() : "";
				String artist = fresh ? handler.focusArtist() : "";
				textC(c, tileLabel(t), cx, y + oy + 6, 0.85f, pw - 20, DIM);
				textC(c, title.isEmpty() ? tr("home.no_media") : title, cx, y + oy + 18, 1.2f, pw - 16, TEXT);
				if (!artist.isEmpty()) textC(c, artist, cx, y + oy + 32, 0.9f, pw - 16, DIM);
				textC(c, tr("home.volume", handler.tileDetail(t)), cx, y + oy + 80, 1.0f, 50, TEXT);
			}
			case RENAME -> {
				textC(c, tr("home.rename"), cx, y + oy + 7, 1.1f, pw - 20, TEXT);
				nameField.setX(x + ox + 10);
				nameField.setY(y + oy + 24);
				nameField.render(c, mx, my, delta);
				textL(c, tr("home.rename_hint"), x + ox + 10, y + oy + 45, 0.8f, DIM);
			}
			case APPS -> textC(c, tr("home.apps"), cx, y + oy + 10, 1.3f, pw - 20, TEXT);
			case CLOCK -> {
				textC(c, tr("home.app_clock"), cx, y + oy + 7, 1.1f, pw - 20, TEXT);
				drawFace(c, cx, y + oy + 72);
				textC(c, tr("home.face_hint"), cx, y + oy + 122, 0.75f, pw - 16, DIM);
			}
			case CALC -> {
				textC(c, tr("home.app_calc"), cx, y + oy + 7, 1.1f, pw - 20, TEXT);
				c.fill(x + ox + 69, y + oy + 21, x + ox + 211, y + oy + 44, 0xFF000000);
				String value = calc.display();
				float scale = Math.min(1.8f, 134f / Math.max(1, textRenderer.getWidth(value)));
				textL(c, value, x + ox + 207 - textRenderer.getWidth(value) * scale, y + oy + 33 - 4 * scale, scale, TEXT);
			}
			case TIMER -> drawTimer(c, ox, oy);
			case NOTES -> textC(c, tr("home.app_notes"), cx, y + oy + 7, 1.1f, pw - 20, TEXT);
			case NOTE_EDIT -> {
				textC(c, tr("home.note_title", noteIndex + 1), cx, y + oy + 7, 1.1f, pw - 20, TEXT);
				nameField.setX(x + ox + 10);
				nameField.setY(y + oy + 24);
				nameField.render(c, mx, my, delta);
				textL(c, tr("home.note_hint"), x + ox + 10, y + oy + 45, 0.8f, DIM);
			}
			default -> {}
		}
		for (Btn b : overlayButtons()) button(c, b, mx, my);
		if (mode == Mode.APPS) drawAppIcons(c, ox, oy);
		if (mode == Mode.NOTES) {
			for (int i = 0; i < HomeApps.NOTES; i++) {
				String note = handler.note(i);
				textL(c, note.isEmpty() ? tr("home.note_empty") : fit(note, 262), x + ox + 13, y + oy + 24 + i * 16, 0.9f,
					note.isEmpty() ? DIM : TEXT);
			}
		}
		m.pop();
	}

	/** The pictures and names on the four app buttons. */
	private void drawAppIcons(DrawContext c, int ox, int oy) {
		String[] names = {"home.app_clock", "home.app_calc", "home.app_timer", "home.app_notes", "home.app_cameras"};
		for (int i = 0; i < names.length; i++) {
			int cx = x + ox + 10 + i * 53 + 24, cy = y + oy + 70;
			switch (i) {
				case 0 -> {
					disc(c, cx, cy, 14, 0xFFE8ECF2);
					c.fill(cx, cy - 10, cx + 2, cy + 1, DARK);
					c.fill(cx, cy - 1, cx + 8, cy + 1, DARK);
				}
				case 1 -> {
					c.fill(cx - 11, cy - 14, cx + 12, cy + 15, 0xFF5C8DFF);
					c.fill(cx - 8, cy - 11, cx + 9, cy - 4, 0xFF10131A);
					for (int k = 0; k < 9; k++) c.fill(cx - 8 + (k % 3) * 6, cy + (k / 3) * 5 - 1, cx - 3 + (k % 3) * 6, cy + (k / 3) * 5 + 3, 0xFFFFFFFF);
				}
				case 2 -> {
					disc(c, cx, cy + 1, 13, 0xFFFF8A5C);
					disc(c, cx, cy + 1, 10, DARK);
					c.fill(cx - 2, cy - 16, cx + 3, cy - 12, 0xFFFF8A5C);
					c.fill(cx, cy - 7, cx + 2, cy + 2, 0xFFFFFFFF);
					c.fill(cx, cy, cx + 6, cy + 2, 0xFFFFFFFF);
				}
				case 4 -> {
					c.fill(cx - 14, cy - 8, cx + 8, cy + 9, 0xFFE8ECF2);
					c.fill(cx + 8, cy - 4, cx + 14, cy + 5, 0xFF8A93A3);
					disc(c, cx - 3, cy, 6, DARK);
					disc(c, cx - 3, cy, 3, 0xFF5C8DFF);
				}
				default -> {
					c.fill(cx - 11, cy - 14, cx + 12, cy + 15, TILE_ON);
					for (int k = 0; k < 5; k++) c.fill(cx - 7, cy - 9 + k * 5, cx + (k == 4 ? 2 : 8), cy - 7 + k * 5, 0xFF7A6A28);
				}
			}
			textC(c, tr(names[i]), cx, y + oy + 96, 0.8f, 45, TEXT);
		}
	}

	private void drawTimer(DrawContext c, int ox, int oy) {
		textC(c, tr("home.app_timer"), x + ox + 140, y + oy + 6, 1.1f, 260, TEXT);
		c.fill(x + ox + 140, y + oy + 20, x + ox + 141, y + oy + 110, EDGE);
		int state = handler.timerState();
		textC(c, tr("home.timer"), x + ox + 71, y + oy + 22, 0.85f, 126, DIM);
		textC(c, ClockFaces.countdown(handler.timerSeconds()), x + ox + 71, y + oy + 35, 2.6f, 126,
			state == HomeApps.RUNNING ? TILE_ON : state == HomeApps.PAUSED ? DIM : TEXT);
		textC(c, tr("home.alarm"), x + ox + 209, y + oy + 22, 0.85f, 126, DIM);
		int minute = handler.alarmMinute();
		String alarm = handler.twentyFour() ? ClockTime.format(minute, true) : ClockTime.format(minute, false) + " " + ClockTime.meridiem(minute);
		textC(c, alarm, x + ox + 209, y + oy + 35, 2.6f, 126, handler.alarmOn() ? TILE_ON : TEXT);
		textC(c, tr(handler.timeServer() ? "home.time_server" : "home.time_game"), x + ox + 209, y + oy + 104, 0.75f, 126, DIM);
		if (handler.ringing() != HomeApps.RING_NONE) {
			textC(c, tr(handler.ringing() == HomeApps.RING_TIMER ? "home.timer_done" : "home.alarm_ringing"), x + ox + 140, y + oy + 111, 1.0f, 200, TILE_ON);
		} else {
			textC(c, tr("home.ring_hint"), x + ox + 140, y + oy + 144, 0.75f, 260, DIM);
		}
	}

	/** The chosen face, large, centred on cx with its middle at cy. */
	private void drawFace(DrawContext c, float cx, float cy) {
		int minute = handler.minuteOfDay();
		boolean h24 = handler.twentyFour();
		String time = ClockTime.format(minute, h24);
		String half = h24 ? "" : ClockTime.meridiem(minute);
		MatrixStack m = c.getMatrices();
		switch (handler.face()) {
			case HomeApps.FACE_ANALOG -> {
				disc(c, cx, cy, 46, 0xFF3A4150);
				disc(c, cx, cy, 43, 0xFFE8ECF2);
				for (int i = 0; i < 12; i++) hand(c, cx, cy, i * 30, i % 3 == 0 ? 33 : 37, 41, i % 3 == 0 ? 2 : 1, DARK);
				hand(c, cx, cy, ClockFaces.hourAngle(minute), -4, 23, 4, DARK);
				hand(c, cx, cy, ClockFaces.minuteAngle(minute), -6, 35, 2, DARK);
				disc(c, cx, cy, 3, 0xFFFF5A4A);
				if (!h24) textL(c, half, cx + 52, cy - 4, 1.0f, DIM);
			}
			case HomeApps.FACE_FLIP -> {
				String[] digits = ClockFaces.flipDigits(minute, h24);
				long now = System.currentTimeMillis();
				int[] left = {-92, -48, 6, 50};
				for (int i = 0; i < 4; i++) {
					if (flipShown[i] != null && !flipShown[i].equals(digits[i])) flipAt[i] = now;
					flipShown[i] = digits[i];
					float open = Math.min(1f, (now - flipAt[i]) / 300f);       // the new card unfolds from the hinge
					float l = cx + left[i];
					c.fill((int) l, (int) cy - 34, (int) l + 42, (int) cy + 34, 0xFF000000);
					m.push();
					m.translate(0, cy, 0);
					m.scale(1, Math.max(0.05f, open), 1);
					c.fill((int) l + 1, -33, (int) l + 41, -1, 0xFF2B303B);
					c.fill((int) l + 1, 1, (int) l + 41, 33, 0xFF222630);
					textC(c, digits[i], l + 21.5f, -22, 6f, 36, TEXT);
					c.fill((int) l, -1, (int) l + 42, 1, 0xFF000000);
					m.pop();
				}
				textC(c, ":", cx, cy - 16, 3f, 10, TEXT);
				if (!h24) textC(c, half, cx + 110, cy - 4, 1.0f, 30, DIM);
			}
			case HomeApps.FACE_WEATHER -> {
				m.push();
				m.translate(cx - 56, cy - 6, 0);
				m.scale(3.2f, 3.2f, 1);
				drawWeatherIcon(c, handler.weather(), handler.daylight(), 0, 0, BG);
				m.pop();
				String[] ids = {"clear", "rain", "thunder", "none"};
				textC(c, time + (h24 ? "" : " " + half), cx + 45, cy - 30, 2.6f, 150, TEXT);
				textC(c, tr("home.weather_" + ids[Math.max(0, Math.min(3, handler.weather()))]), cx + 45, cy - 2, 1.6f, 150, TEXT);
				textC(c, tr(handler.weather() == 3 ? "home.weather" : handler.daylight() ? "home.daytime" : "home.nighttime"), cx + 45, cy + 18, 1.0f, 150, DIM);
				textC(c, tr("home.day", handler.day()), cx + 45, cy + 31, 0.9f, 150, DIM);
			}
			default -> {
				textC(c, time, cx, cy - 30, 6f, 220, TEXT);
				textC(c, (h24 ? "" : half + "  ") + tr("home.day", handler.day()), cx, cy + 24, 1.1f, 200, DIM);
			}
		}
	}

	/** A clock hand or tick: a bar from distance `from` to `to` from the centre, turned `degrees` clockwise from 12. */
	private void hand(DrawContext c, float cx, float cy, float degrees, int from, int to, int width, int color) {
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(cx, cy, 0);
		m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees));
		m.translate(-width / 2f, 0, 0);
		c.fill(0, -to, width, -from, color);
		m.pop();
	}

	@Override
	public void render(DrawContext c, int mx, int my, float delta) {
//#if MC >= 12002
		renderBackground(c, mx, my, delta);
//#else
		renderBackground(c);
//#endif
		c.fill(x - 3, y - 3, x + W + 3, y + H + 3, EDGE);
		c.fillGradient(x, y, x + W, y + H, 0xFF000000 | Wallpapers.top(handler.wallpaper()), 0xFF000000 | Wallpapers.bottom(handler.wallpaper()));
		drawMain(c, mx, my);
		if (mode != Mode.NONE) drawOverlay(c, mx, my, delta);
	}

	/** The text, cut short with ... if it is wider than max (unscaled pixels). */
	private String fit(String text, int max) {
		if (textRenderer.getWidth(text) <= max) return text;
		return textRenderer.trimToWidth(text, max - textRenderer.getWidth("...")) + "...";
	}

	private void disc(DrawContext c, float cx, float cy, int r, int color) {
		for (int dy = -r; dy <= r; dy++) {
			int half = (int) Math.round(Math.sqrt(r * r - dy * dy + 0.3));
			c.fill((int) cx - half, (int) cy + dy, (int) cx + half + 1, (int) cy + dy + 1, color);
		}
	}

	private void drawCloud(DrawContext c, float cx, float cy, int color) {
		disc(c, cx - 5, cy + 1, 4, color);
		disc(c, cx + 1, cy - 2, 5, color);
		disc(c, cx + 6, cy + 1, 4, color);
		c.fill((int) cx - 8, (int) cy + 1, (int) cx + 10, (int) cy + 6, color);
	}

	/** Sun, moon, rain cloud or storm cloud, centred on (ix, iy). */
	private void drawWeatherIcon(DrawContext c, int code, boolean day, float ix, float iy, int behind) {
		switch (code) {
			case 0 -> {
				if (day) {
					disc(c, ix, iy, 6, 0xFFFFD84A);
				} else {
					disc(c, ix, iy, 6, 0xFFE8ECF2);
					disc(c, ix + 3, iy - 2, 5, behind);      // the bite out of the moon
				}
			}
			case 1 -> {
				drawCloud(c, ix, iy - 2, 0xFF9AA3B5);
				for (int i = 0; i < 3; i++) c.fill((int) ix - 6 + i * 5, (int) iy + 6, (int) ix - 5 + i * 5, (int) iy + 10, 0xFF5CA8FF);
			}
			case 2 -> {
				drawCloud(c, ix, iy - 3, 0xFF6C7587);
				c.fill((int) ix, (int) iy + 4, (int) ix + 2, (int) iy + 8, 0xFFFFD84A);
				c.fill((int) ix - 2, (int) iy + 7, (int) ix + 1, (int) iy + 9, 0xFFFFD84A);
				c.fill((int) ix - 3, (int) iy + 8, (int) ix - 1, (int) iy + 12, 0xFFFFD84A);
			}
			default -> textC(c, "-", ix, iy - 4, 1.6f, 20, DIM);
		}
	}

	/** A computer device: its own icon, its name and what it is doing. */
	private void drawComputerTile(DrawContext c, int t, int tx, int ty, boolean on, int mx, int my) {
		float cx = x + tx + TILE_W / 2f;
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(x + tx + 6, y + ty + 6, 0);
		m.scale(1.5f, 1.5f, 1);
		c.drawItem(new ItemStack(net.minecraft.registry.Registries.ITEM.get(handler.tileIcon(t))), 0, 0);
		m.pop();
		textC(c, handler.tileName(t), cx, y + ty + 30, 0.9f, TILE_W - 6, on ? DARK : TEXT);
		String state = switch (handler.tileKind(t)) {
			case HomeViewScreenHandler.K_BUTTON -> tr("home.press");
			case HomeViewScreenHandler.K_SLIDER -> handler.tileDetail(t) + " " + handler.tileUnit(t);
			case HomeViewScreenHandler.K_MEDIA -> tr(on ? "home.playing" : "home.paused");
			default -> tr(on ? "home.on" : "home.off");
		};
		textC(c, state, cx, y + ty + 38, 0.8f, TILE_W - 6, on ? 0xFF5A4A10 : DIM);
		if (editing) return;
		// rename pencil
		boolean penHover = in(mx, my, tx + TILE_W - 14, ty + 18, 12, 12);
		int pc = penHover ? (on ? 0xFF000000 : 0xFFFFFFFF) : (on ? 0xFF7A6A28 : 0xFF6F7888);
		for (int i = 0; i < 5; i++) c.fill(x + tx + TILE_W - 12 + i, y + ty + 26 - i, x + tx + TILE_W - 10 + i, y + ty + 28 - i, pc);
		c.fill(x + tx + TILE_W - 13, y + ty + 27, x + tx + TILE_W - 11, y + ty + 29, pc);
	}

	/** Clock, weather and the computer-made widgets. */
	private void drawWidgetTile(DrawContext c, int t, int tx, int ty, boolean on, int mx0, int my0) {
		int kind = handler.tileKind(t);
		int dim = on ? 0xFF5A4A10 : DIM;
		int fg = on ? DARK : TEXT;
		float cx = x + tx + TILE_W / 2f;
		int left = x + tx, top = y + ty;
		String label = handler.tileName(t);
		if (handler.tileIndex(t) - 1 >= HomeViewScreenHandler.DEVICE_WIDGET) {
			drawComputerTile(c, t, tx, ty, on, mx0, my0);
			return;
		}
		switch (kind) {
			case HomeViewScreenHandler.K_CLOCK -> {
				int minute = handler.minuteOfDay();
				boolean h24 = handler.twentyFour();
				String time = ClockTime.format(minute, h24) + (h24 ? "" : " " + ClockTime.meridiem(minute));
				textC(c, time, cx, top + 8, 1.7f, TILE_W - 6, TEXT);
				textC(c, tr("home.day", handler.tileDetail(t)), cx, top + 26, 0.9f, TILE_W - 6, DIM);
				textC(c, tr(handler.timeServer() ? "home.time_server" : "home.time_game"), cx, top + 37, 0.8f, TILE_W - 6, DIM);
			}
			case HomeViewScreenHandler.K_WEATHER -> {
				int code = handler.tileDetail(t);
				boolean day = handler.tileExtra(t) != 0;
				drawWeatherIcon(c, code, day, cx, top + 14, 0xFF2A2F3A);
				String[] ids = {"clear", "rain", "thunder", "none"};
				textC(c, tr("home.weather_" + ids[Math.max(0, Math.min(3, code))]), cx, top + 30, 0.95f, TILE_W - 6, TEXT);
				textC(c, tr(code == 3 ? "home.weather" : day ? "home.daytime" : "home.nighttime"), cx, top + 38, 0.8f, TILE_W - 6, DIM);
			}
			case HomeViewScreenHandler.K_SWITCH -> {
				c.fill((int) cx - 12, top + 8, (int) cx + 12, top + 20, on ? 0xFF8A6A10 : 0xFF555D6C);
				c.fill(on ? (int) cx + 2 : (int) cx - 11, top + 9, on ? (int) cx + 11 : (int) cx - 2, top + 19, 0xFFFFFFFF);
				textC(c, label, cx, top + 30, 0.9f, TILE_W - 6, fg);
				textC(c, tr(on ? "home.on" : "home.off"), cx, top + 38, 0.8f, TILE_W - 6, dim);
			}
			case HomeViewScreenHandler.K_BUTTON -> {
				disc(c, cx, top + 14, 8, 0xFF1A1D24);
				disc(c, cx, top + 14, 6, 0xFF5C8DFF);
				textC(c, label, cx, top + 30, 0.9f, TILE_W - 6, fg);
				textC(c, tr("home.press"), cx, top + 38, 0.8f, TILE_W - 6, dim);
			}
			case HomeViewScreenHandler.K_SLIDER -> {
				int min = handler.tileExtra(t), max = handler.tileExtra2(t), value = handler.tileDetail(t);
				int bx = left + 8, bw = TILE_W - 16;
				c.fill(bx, top + 12, bx + bw, top + 18, 0xFF555D6C);
				int fillW = max > min ? Math.round(bw * (value - min) / (float) (max - min)) : 0;
				c.fill(bx, top + 12, bx + fillW, top + 18, 0xFFF5D77A);
				c.fill(bx + Math.max(0, Math.min(bw - 3, fillW - 1)), top + 9, bx + Math.max(0, Math.min(bw - 3, fillW - 1)) + 3, top + 21, 0xFFFFFFFF);
				textC(c, label, cx, top + 30, 0.9f, TILE_W - 6, fg);
				textC(c, value + " " + handler.tileUnit(t), cx, top + 38, 0.8f, TILE_W - 6, dim);
			}
			case HomeViewScreenHandler.K_MEDIA -> {
				if (on) {
					c.fill((int) cx - 5, top + 7, (int) cx - 1, top + 21, fg);
					c.fill((int) cx + 2, top + 7, (int) cx + 6, top + 21, fg);
				} else {
					for (int i = 0; i < 7; i++) c.fill((int) cx - 4 + i, top + 8 + i, (int) cx - 3 + i, top + 20 - i, fg);
				}
				textC(c, label, cx, top + 30, 0.9f, TILE_W - 6, fg);
				textC(c, tr(on ? "home.playing" : "home.paused"), cx, top + 38, 0.8f, TILE_W - 6, dim);
			}
			default -> {}
		}
	}

	/** Edit mode: a frame round the tile, gold and thick for the one that is picked up. */
	private void outline(DrawContext c, int t, int tx, int ty) {
		boolean picked = handler.pickedTile() == t;
		int color = picked ? 0xFFF5D77A : handler.carrying() ? 0xCC7CE08A : 0x88FFFFFF;
		int w = picked ? 2 : 1;
		int l = x + tx, tp = y + ty;
		c.fill(l, tp, l + TILE_W, tp + w, color);
		c.fill(l, tp + TILE_H - w, l + TILE_W, tp + TILE_H, color);
		c.fill(l, tp, l + w, tp + TILE_H, color);
		c.fill(l + TILE_W - w, tp, l + TILE_W, tp + TILE_H, color);
	}

	private static final int HIDE_W = 22, HIDE_H = 9;

	private boolean canHide(int t) {
		int kind = handler.tileKind(t);
		return kind != HomeViewScreenHandler.K_CLOCK && kind != HomeViewScreenHandler.K_WEATHER;
	}

	private void arrow(DrawContext c, int left, String label, boolean active, int mx, int my) {
		boolean hover = active && in(mx, my, left, 36, TabStrip.ARROW, 14);
		c.fill(x + left, y + 36, x + left + TabStrip.ARROW, y + 50, hover ? BTN_HOVER : PILL);
		textC(c, label, x + left + TabStrip.ARROW / 2f, y + 40, 0.85f, TabStrip.ARROW - 2, active ? TEXT : DIM);
	}

	/** Edit mode: hidden tiles are dimmed, and each device tile gets its Hide / Show button. */
	private void editMarks(DrawContext c, int t, int tx, int ty, int mx, int my) {
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(0, 0, 200);                     // above the item icons
		boolean hidden = handler.tileHidden(t);
		if (hidden) c.fill(x + tx, y + ty, x + tx + TILE_W, y + ty + TILE_H, 0x99000000);
		outline(c, t, tx, ty);
		if (canHide(t)) {
			int left = tx + TILE_W - HIDE_W - 1, top = ty + 1;
			boolean hover = in(mx, my, left, top, HIDE_W, HIDE_H);
			c.fill(x + left, y + top, x + left + HIDE_W, y + top + HIDE_H, hover ? BTN_HOVER : BTN);
			textC(c, tr(hidden ? "home.show" : "home.hide"), x + left + HIDE_W / 2f, y + top + 2, 0.7f, HIDE_W - 2, TEXT);
		}
		m.pop();
	}

	private void drawMain(DrawContext c, int mx, int my) {
		info = "";
		// header: time on the left, home name and summary on the right
		int minute = handler.minuteOfDay();
		boolean h24 = handler.twentyFour();
		textL(c, ClockTime.format(minute, h24), x + 12, y + 8, 2.4f, TEXT);
		if (!h24) {
			textL(c, ClockTime.meridiem(minute), x + 12 + textRenderer.getWidth(ClockTime.format(minute, false)) * 2.4f + 3, y + 18, 1.0f, DIM);
		}
		textL(c, tr(handler.timeServer() ? "home.time_server" : "home.time_game"), x + 12, y + 29, 0.6f, DIM);
		// edit (rearrange) button: four little squares
		boolean editHover = in(mx, my, W - 42, 6, 14, 14);
		c.fill(x + W - 42, y + 6, x + W - 28, y + 20, editing ? TILE_ON : editHover ? BTN_HOVER : PILL);
		for (int i = 0; i < 4; i++) {
			int sx = x + W - 39 + (i % 2) * 5, sy = y + 9 + (i / 2) * 5;
			c.fill(sx, sy, sx + 4, sy + 4, editing ? DARK : TEXT);
		}
		// apps button: a small 3x3 grid; blinks while the timer or alarm rings
		boolean ringing = handler.ringing() != HomeApps.RING_NONE;
		boolean appsHover = in(mx, my, W - 60, 6, 14, 14);
		c.fill(x + W - 60, y + 6, x + W - 46, y + 20, ringing && flash() ? TILE_ON : appsHover ? BTN_HOVER : PILL);
		for (int i = 0; i < 9; i++) {
			int sx = x + W - 58 + (i % 3) * 4, sy = y + 8 + (i / 3) * 4;
			c.fill(sx, sy, sx + 2, sy + 2, ringing && flash() ? DARK : TEXT);
		}
		// settings button
		boolean gearHover = in(mx, my, W - 24, 6, 14, 14);
		c.fill(x + W - 24, y + 6, x + W - 10, y + 20, gearHover ? BTN_HOVER : PILL);
		for (int i = 0; i < 3; i++) c.fill(x + W - 21, y + 9 + i * 4, x + W - 13, y + 10 + i * 4, TEXT);
		String name = handler.homeName().isEmpty()
			? Text.translatable("gui.cc_furniture.home.title").getString()
			: Text.translatable("gui.cc_furniture.home.title_of", handler.homeName()).getString();
		textC(c, name, x + W - 120, y + 9, 1.0f, 104, TEXT);
		String summary = Text.translatable("gui.cc_furniture.home.summary", handler.devicesOn(), handler.total()).getString();
		if (handler.temperature() > -100) summary += "  " + handler.temperature() + "\u00B0C";
		textC(c, summary, x + W - 120, y + 21, 0.85f, 104, DIM);

		if (!handler.linked()) {
			textC(c, Text.translatable("gui.cc_furniture.home.offline").getString(), x + W / 2f, y + 90, 1.2f, 280, DIM);
			return;
		}
		if (handler.tileIndex(0) <= 0) {
			textC(c, tr(handler.hiddenCount() > 0 && !editing ? "home.all_hidden" : "home.empty"), x + W / 2f, y + 90, 1.0f, 280, DIM);
		}

		// room tabs
		TabStrip.Layout strip = tabs();
		for (TabStrip.Tab tab : strip.tabs()) {
			boolean on = tab.item() == handler.room();
			c.fill(x + tab.left(), y + 36, x + tab.left() + tab.width(), y + 50, on ? PILL_ON : PILL);
			String label = tab.item() < 0 ? tr("home.all") : roomName(tab.item());
			textC(c, label, x + tab.left() + tab.width() / 2f, y + 40, 0.85f, tab.width() - 4, on ? DARK : TEXT);
		}
		if (strip.scrolls()) {
			arrow(c, strip.leftArrow(), "<", strip.scroll() > 0, mx, my);
			arrow(c, strip.rightArrow(), ">", strip.scroll() < strip.maxScroll(), mx, my);
		}

		if (handler.doorbellRinging()) {
			c.fill(x + 12, y + 36, x + W - 12, y + 50, flash() ? TILE_ON : TILE_ON_HOVER);
			textC(c, tr("home.doorbell_banner"), x + W / 2f, y + 40, 0.9f, W - 32, DARK);
		}

		// device tiles
		for (int t = 0; t < HomeViewScreenHandler.TILES; t++) {
			if (handler.tileIndex(t) <= 0) continue;
			int tx = tileX(t), ty = tileY(t);
			boolean hover = in(mx, my, tx, ty, TILE_W, TILE_H);
			boolean on = handler.tileOn(t);
			DeviceType type = handler.tileType(t);
			c.fill(x + tx, y + ty, x + tx + TILE_W, y + ty + TILE_H, on ? (hover ? TILE_ON_HOVER : TILE_ON) : (hover ? TILE_OFF_HOVER : TILE_OFF));
			if (handler.tileKind(t) != HomeViewScreenHandler.K_DEVICE) {
				drawWidgetTile(c, t, tx, ty, on, mx, my);
				if (editing) editMarks(c, t, tx, ty, mx, my);
				continue;
			}
			ItemStack icon = SmartDevices.icon(type);
			MatrixStack m = c.getMatrices();
			m.push();
			m.translate(x + tx + 6, y + ty + 6, 0);
			m.scale(1.5f, 1.5f, 1);
			c.drawItem(icon, 0, 0);
			m.pop();
			String name2 = tileLabel(t);
			textC(c, name2, x + tx + TILE_W / 2f, y + ty + 30, 0.9f, TILE_W - 6, on ? DARK : TEXT);
			String state;
			if (type.isDoor()) {
				state = tr(on ? "home.door_open" : type == DeviceType.SMART_DOOR ? "home.door_closed"
					: handler.tileDetail(t) == 1 ? "home.door_locked" : "home.door_unlocked");
			} else if (type == DeviceType.DOORBELL) {
				state = tr(on ? "home.ringing" : "home.view_camera");
			} else if (type.isSmartLight()) {
				int detail = handler.tileDetail(t);
				int rgb = net.minecraft.util.DyeColor.byId(Math.max(0, detail / 10) % 16).getFireworkColor();
				c.fill(x + tx + TILE_W - 16, y + ty + 6, x + tx + TILE_W - 6, y + ty + 16, 0xFF000000);
				c.fill(x + tx + TILE_W - 15, y + ty + 7, x + tx + TILE_W - 7, y + ty + 15, 0xFF000000 | rgb);
				state = on ? Text.translatable("gui.cc_furniture.home.brightness", detail % 10).getString()
					: Text.translatable("gui.cc_furniture.home.state_off").getString();
			} else if (type == DeviceType.SMART_DIMMER) {
				state = on ? tr("home.level", handler.tileDetail(t)) : tr("home.off");
			} else if (type == DeviceType.THERMOSTAT) {
				int mode2 = handler.tileExtra(t) % 10;
				String[] ids = {"off", "cool", "heat", "auto"};
				String label = tr("thermostat." + ids[Math.max(0, Math.min(3, mode2))]);
				state = mode2 == 0 ? (handler.tileDetail(t) > -100 ? handler.tileDetail(t) + "\u00B0 " : "") + label
					: (handler.tileDetail(t) > -100 ? handler.tileDetail(t) + "\u00B0 " : "") + label + " " + handler.tileExtra(t) / 10 + "\u00B0";
			} else state = Text.translatable("gui.cc_furniture.home.state_" + (type == DeviceType.SMART_BUTTON ? "button_" : type == DeviceType.MOTION_SENSOR ? "motion_" : type.kind == DeviceType.Kind.MACHINE ? "machine_" : type == DeviceType.BLINDS ? "blinds_" : "") + (on ? "on" : "off")).getString();
			textC(c, state, x + tx + TILE_W / 2f, y + ty + 38, 0.8f, TILE_W - 6, on ? 0xFF5A4A10 : DIM);
			if (editing) {
				editMarks(c, t, tx, ty, mx, my);
				continue;
			}
			// rename pencil
			boolean penHover = in(mx, my, tx + TILE_W - 14, ty + 18, 12, 12);
			int pc = penHover ? (on ? 0xFF000000 : 0xFFFFFFFF) : (on ? 0xFF7A6A28 : 0xFF6F7888);
			for (int i = 0; i < 5; i++) c.fill(x + tx + TILE_W - 12 + i, y + ty + 26 - i, x + tx + TILE_W - 10 + i, y + ty + 28 - i, pc);
			c.fill(x + tx + TILE_W - 13, y + ty + 27, x + tx + TILE_W - 11, y + ty + 29, pc);
			if (hover && type == DeviceType.THERMOSTAT) {
				info = tr("home.thermostat_hint");
			}
			if (hover && type == DeviceType.SMART_DIMMER) info = tr("home.dimmer_hint");
			if (hover && type == DeviceType.SMART_CAMERA) info = tr("home.camera_hint");
			if (hover && type == DeviceType.LOCKED_SMART_DOOR) info = tr("home.lock_hint");
			if (hover && type.isSmartLight()) {
				info = tr("home.light_hint");
			}
			if (handler.tileRoom(t) > 0 && handler.room() < 0 && !type.isSmartLight()) {
				textL(c, fit(roomName(handler.tileRoom(t)), 46), x + tx + 33, y + ty + 6, 0.65f, on ? 0xFF5A4A10 : DIM);
			}
		}

		// scenes and paging
		if (editing) {
			String[] labels = {tr("home.move_end"), tr("home.cancel")};
			for (int i = 0; i < 2; i++) {
				boolean hover = handler.carrying() && in(mx, my, 12 + i * 76, 166, 72, 16);
				c.fill(x + 12 + i * 76, y + 166, x + 84 + i * 76, y + 182, hover ? TILE_OFF_HOVER : PILL);
				textC(c, labels[i], x + 48 + i * 76, y + 170, 0.9f, 66, handler.carrying() ? TEXT : DIM);
			}
			info = tr(handler.carrying() ? "home.edit_drop" : "home.edit_pick");
		}
		for (int s = 0; !editing && s < Scene.values().length; s++) {
			boolean hover = in(mx, my, 12 + s * 76, 166, 72, 16);
			c.fill(x + 12 + s * 76, y + 166, x + 84 + s * 76, y + 182, hover ? TILE_OFF_HOVER : PILL);
			textC(c, Text.translatable("gui.cc_furniture.home.scene_" + Scene.values()[s].id).getString(),
				x + 48 + s * 76, y + 170, 0.9f, 66, TEXT);
		}
		c.fill(x + 246, y + 166, x + 264, y + 182, in(mx, my, 246, 166, 18, 16) ? TILE_OFF_HOVER : PILL);
		c.fill(x + 270, y + 166, x + 288, y + 182, in(mx, my, 270, 166, 18, 16) ? TILE_OFF_HOVER : PILL);
		textC(c, "<", x + 255, y + 170, 1.0f, 14, TEXT);
		textC(c, ">", x + 279, y + 170, 1.0f, 14, TEXT);
		textC(c, (handler.page() + 1) + "/" + handler.pages(), x + 267, y + 157, 0.8f, 40, DIM);
		if (ringing) info = tr(handler.ringing() == HomeApps.RING_TIMER ? "home.timer_done" : "home.alarm_ringing") + " - " + tr("home.open_to_stop");
		if (info.isEmpty() && !handler.canControl()) info = tr("home.view_only");
		if (!info.isEmpty()) textL(c, textRenderer.trimToWidth(info, 280), x + 12, y + 156, 0.8f, TEXT);
	}
}
