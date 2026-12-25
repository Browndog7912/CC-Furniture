package com.ccfurniture.client;

import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.climate.Climate;
import com.ccfurniture.smarthome.SmartHomeNetworking;
import com.ccfurniture.smarthome.Wallpapers;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.network.PacketByteBuf;
import java.util.ArrayList;
import java.util.List;
import com.ccfurniture.screen.HomeViewScreenHandler;
import com.ccfurniture.smarthome.DeviceType;
import com.ccfurniture.smarthome.Scene;
import com.ccfurniture.smarthome.SmartDevices;
import com.ccfurniture.util.ClockTime;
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

	private enum Mode { NONE, SETTINGS, THERMO, RENAME, SLIDER, MEDIA }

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

	@Override
	public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
		if (mode == Mode.NONE && handler.linked() && in(mx, my, 12, 36, W - 24, 14)) {
			double amount = vertical != 0 ? vertical : horizontal;
			if (amount != 0) tabScroll += amount > 0 ? -1 : 1;    // tabs() keeps it in range
			return true;
		}
		return super.mouseScrolled(mx, my, horizontal, vertical);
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

	private int panelW() { return mode == Mode.SETTINGS ? 220 : 200; }
	private int panelH() {
		return switch (mode) { case SETTINGS -> 172; case THERMO -> 124; case SLIDER -> 100; case MEDIA -> 118; default -> 84; };
	}
	private int px() { return (W - panelW()) / 2; }
	private int py() { return (H - panelH()) / 2; }

	private void openRename(int t) {
		targetIndex = handler.tileIndex(t) - 1;
		nameField = new TextFieldWidget(textRenderer, 0, 0, 180, 16, Text.empty());
		nameField.setMaxLength(SmartHomeServerBlockEntity.MAX_DEVICE_NAME);
		nameField.setText(handler.tileName(t));
		nameField.setFocused(true);
		mode = Mode.RENAME;
	}

	private void sendName(String text) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeInt(0);
		buf.writeInt(targetIndex);
		buf.writeString(text, 64);
		ClientPlayNetworking.send(SmartHomeNetworking.RENAME, buf);
		mode = Mode.NONE;
	}

	/** The buttons of the open dialog, relative to the screen's top left corner. */
	private List<Btn> overlayButtons() {
		List<Btn> l = new ArrayList<>();
		int ox = px(), oy = py();
		switch (mode) {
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
				int base = HomeViewScreenHandler.WIDGET + targetIndex * 16;
				l.add(new Btn(ox + 14, oy + 22, 26, 22, "-", false, -1, () -> click(base + 3)));
				l.add(new Btn(ox + panelW() - 40, oy + 22, 26, 22, "+", false, -1, () -> click(base + 4)));
				l.add(new Btn(ox + panelW() / 2 - 30, oy + panelH() - 22, 60, 16, tr("home.done"), false, -1, () -> mode = Mode.NONE));
			}
			case MEDIA -> {
				int base = HomeViewScreenHandler.WIDGET + targetIndex * 16;
				int tw = tileOfWidget(targetIndex);
				boolean playing = tw >= 0 && handler.tileOn(tw);
				l.add(new Btn(ox + 30, oy + 52, 36, 18, "|<", false, -1, () -> click(base + 1)));
				l.add(new Btn(ox + 82, oy + 52, 36, 18, playing ? "||" : ">", playing, -1, () -> click(base)));
				l.add(new Btn(ox + 134, oy + 52, 36, 18, ">|", false, -1, () -> click(base + 2)));
				l.add(new Btn(ox + 48, oy + 76, 24, 16, "-", false, -1, () -> click(base + 3)));
				l.add(new Btn(ox + 128, oy + 76, 24, 16, "+", false, -1, () -> click(base + 4)));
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
					click(HomeViewScreenHandler.SLIDER_SET + targetIndex * 32 + Math.max(0, Math.min(20, pos)));
					return true;
				}
				if (mode == Mode.RENAME) nameField.mouseClicked(mx, my, button);
				else if (!in(mx, my, px(), py(), panelW(), panelH())) mode = Mode.NONE;
			}
			return true;
		}
		if (in(mx, my, W - 24, 6, 14, 14)) {
			if (button == 0) mode = Mode.SETTINGS;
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
				if (kind == HomeViewScreenHandler.K_DEVICE) {
					if (button == 0 && in(mx, my, tileX(t) + TILE_W - 14, tileY(t) + 18, 12, 12)) {
						openRename(t);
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
				} else if (kind == HomeViewScreenHandler.K_GROUP) {
					boolean smart = handler.tileDetail(t) > -100;
					if (smart && (hasShiftDown() || button == 1)) {
						click((hasShiftDown() ? HomeViewScreenHandler.COLOR : HomeViewScreenHandler.BRIGHTNESS) + t);
					} else if (button == 0) {
						click(t);
					}
				} else if (kind == HomeViewScreenHandler.K_SWITCH || kind == HomeViewScreenHandler.K_BUTTON) {
					if (button == 0) click(t);
				} else if (kind == HomeViewScreenHandler.K_MEDIA && button == 1) {
					click(t);                                     // right-click: play / pause
				} else if (kind == HomeViewScreenHandler.K_SLIDER || kind == HomeViewScreenHandler.K_MEDIA) {
					click(HomeViewScreenHandler.FOCUS + idx);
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
			if (keyCode == 256) { mode = Mode.NONE; return true; }                       // escape closes the dialog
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
		if (mode == Mode.RENAME) return nameField.charTyped(chr, modifiers);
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
			default -> {}
		}
		for (Btn b : overlayButtons()) button(c, b, mx, my);
		m.pop();
	}

	@Override
	public void render(DrawContext c, int mx, int my, float delta) {
		renderBackground(c, mx, my, delta);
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

	/** Clock, weather and the computer-made widgets. */
	private void drawWidgetTile(DrawContext c, int t, int tx, int ty, boolean on, int mx0, int my0) {
		int kind = handler.tileKind(t);
		int dim = on ? 0xFF5A4A10 : DIM;
		int fg = on ? DARK : TEXT;
		float cx = x + tx + TILE_W / 2f;
		int left = x + tx, top = y + ty;
		String label = handler.tileName(t);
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
				float ix = cx, iy = top + 14;
				switch (code) {
					case 0 -> {
						if (day) {
							disc(c, ix, iy, 6, 0xFFFFD84A);
						} else {
							disc(c, ix, iy, 6, 0xFFE8ECF2);
							disc(c, ix + 3, iy - 2, 5, 0xFF2A2F3A);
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
				String[] ids = {"clear", "rain", "thunder", "none"};
				textC(c, tr("home.weather_" + ids[Math.max(0, Math.min(3, code))]), cx, top + 30, 0.95f, TILE_W - 6, TEXT);
				textC(c, tr(code == 3 ? "home.weather" : day ? "home.daytime" : "home.nighttime"), cx, top + 38, 0.8f, TILE_W - 6, DIM);
			}
			case HomeViewScreenHandler.K_GROUP -> {
				MatrixStack m = c.getMatrices();
				m.push();
				m.translate(left + 6, top + 6, 0);
				m.scale(1.5f, 1.5f, 1);
				c.drawItem(SmartDevices.icon(DeviceType.CEILING_LIGHT), 0, 0);
				m.pop();
				int detail = handler.tileDetail(t);
				String state = tr("home.group_state", handler.tileExtra(t));
				if (detail > -100) {
					int rgb = net.minecraft.util.DyeColor.byId(Math.max(0, detail / 10) % 16).getFireworkColor();
					c.fill(left + TILE_W - 16, top + 6, left + TILE_W - 6, top + 16, 0xFF000000);
					c.fill(left + TILE_W - 15, top + 7, left + TILE_W - 7, top + 15, 0xFF000000 | rgb);
					if (on) state = tr("home.brightness", detail % 10);
				}
				textC(c, label, cx, top + 30, 0.9f, TILE_W - 6, fg);
				textC(c, state, cx, top + 38, 0.8f, TILE_W - 6, dim);
				if (in(mx0, my0, tileX(t), tileY(t), TILE_W, TILE_H) && detail > -100 && !editing) {
					info = tr("home.light_hint");
				}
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
		// settings button
		boolean gearHover = in(mx, my, W - 24, 6, 14, 14);
		c.fill(x + W - 24, y + 6, x + W - 10, y + 20, gearHover ? BTN_HOVER : PILL);
		for (int i = 0; i < 3; i++) c.fill(x + W - 21, y + 9 + i * 4, x + W - 13, y + 10 + i * 4, TEXT);
		String name = handler.homeName().isEmpty()
			? Text.translatable("gui.cc_furniture.home.title").getString()
			: Text.translatable("gui.cc_furniture.home.title_of", handler.homeName()).getString();
		textC(c, name, x + W - 112, y + 9, 1.0f, 118, TEXT);
		String summary = Text.translatable("gui.cc_furniture.home.summary", handler.devicesOn(), handler.total()).getString();
		if (handler.temperature() > -100) summary += "  " + handler.temperature() + "\u00B0C";
		textC(c, summary, x + W - 112, y + 21, 0.85f, 118, DIM);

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
			if (type.isSmartLight()) {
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
		if (info.isEmpty() && !handler.canControl()) info = tr("home.view_only");
		if (!info.isEmpty()) textL(c, textRenderer.trimToWidth(info, 280), x + 12, y + 156, 0.8f, TEXT);
	}
}
