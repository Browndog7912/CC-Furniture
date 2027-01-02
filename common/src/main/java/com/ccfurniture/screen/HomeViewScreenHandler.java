package com.ccfurniture.screen;

import com.ccfurniture.blockentity.HomeViewBlockEntity;
import com.ccfurniture.blockentity.SmartComputerBlockEntity;
import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.climate.Climate;
import com.ccfurniture.smarthome.CustomWidget;
import com.ccfurniture.smarthome.DeviceType;
import com.ccfurniture.smarthome.NameCodec;
import com.ccfurniture.smarthome.Scene;
import com.ccfurniture.smarthome.Wallpapers;
import com.ccfurniture.util.ClockTime;
import com.ccfurniture.util.HomeApps;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The home view: tiles (TILES per page) for the built-in widgets (clock, weather), the linked devices and the widgets
 * computers added, plus room tabs and scenes. The server works out what is shown.
 * Button ids: a tile (0..TILES-1), PREV, NEXT, ROOM + (room + 1) (ROOM itself is "all"), SCENE + scene, ...
 */
public class HomeViewScreenHandler extends ScreenHandler {
	public static final int TILES = 8;
	public static final int PREV = 10;
	public static final int NEXT = 11;
	public static final int ROOM = 20;
	public static final int SCENE = 40;
	/** Right-click on a smart light tile: next brightness. Shift-click: next colour. TILE + t. */
	public static final int BRIGHTNESS = 60;
	public static final int COLOR = 70;
	/** This view's settings (everybody who may control the home can change them). */
	public static final int TIME_GAME = 80;
	public static final int TIME_SERVER = 81;
	public static final int FORMAT_12 = 82;
	public static final int FORMAT_24 = 83;
	public static final int SHOW_CLOCK = 84;
	public static final int SHOW_WEATHER = 85;
	/** WALLPAPER + n picks wallpaper n. */
	public static final int WALLPAPER = 90;
	/** Edit mode: HIDE + t hides tile t, or shows it again. */
	public static final int HIDE = 100;
	/** The screen entered or left edit mode (hidden tiles are listed only in edit mode). */
	public static final int EDIT_ON = 108;
	public static final int EDIT_OFF = 109;
	/** Thermostat controls: THERMOSTAT + device index * 8 + action (see the T_ constants). */
	public static final int THERMOSTAT = 100_000;
	public static final int T_DOWN = 0;
	public static final int T_UP = 1;
	/** T_MODE + Climate.Mode ordinal. */
	public static final int T_MODE = 2;
	/** Computer-made widgets: WIDGET + k * 16 + action (SmartHomeServerBlockEntity.A_*). */
	public static final int WIDGET = 2000;
	/** The slider bar was clicked: SLIDER_SET + k * 32 + position (0 - 20). */
	public static final int SLIDER_SET = 3000;
	/** Tells the server which widget's details (media title, ...) to send: FOCUS + k. */
	public static final int FOCUS = 4100;
	/** Rearranging: PICK + t picks tile t up, DROP + t swaps the picked tile with tile t, MOVE_END puts it last. */
	public static final int PICK = 5100;
	public static final int DROP = 5200;
	public static final int MOVE_END = 5300;
	public static final int CANCEL_MOVE = 5301;

	/** The apps. FACE + face picks what the block's screen shows. */
	public static final int FACE = 6000;
	/** APP + one of the A_ actions: the timer and the alarm. */
	public static final int APP = 6100;
	public static final int A_MINUTE_DOWN = 0, A_MINUTE_UP = 1, A_SECONDS_DOWN = 2, A_SECONDS_UP = 3, A_START = 4, A_RESET = 5,
		A_ALARM_HOUR_DOWN = 6, A_ALARM_HOUR_UP = 7, A_ALARM_MIN_DOWN = 8, A_ALARM_MIN_UP = 9, A_ALARM_TOGGLE = 10, A_STOP = 11;
	/** NOTE_DELETE + i empties note i. (Writing a note is a packet, like renaming.) */
	public static final int NOTE_DELETE = 6200;

	/** CAMERA + t watches the camera on tile t; CAMERAS opens the first camera. */
	public static final int CAMERA = 7000;
	public static final int CAMERAS = 7100;
	/** LOCK + t locks or unlocks the door on tile t; DOORBELL_VIEW watches the doorbell that is ringing. */
	public static final int LOCK = 7200;
	public static final int DOORBELL_VIEW = 7300;

	/** Computer devices use the widget tiles with numbers from here; their button ids have their own ranges. */
	public static final int DEVICE_WIDGET = SmartHomeServerBlockEntity.DEVICE_WIDGET;
	private static final int DEVICE_BUTTON = 20000, DEVICE_SLIDER = 40000, DEVICE_FOCUS = 80000;

	public static int widgetButton(int k, int action) {
		return k >= DEVICE_WIDGET ? DEVICE_BUTTON + (k - DEVICE_WIDGET) * 16 + action : WIDGET + k * 16 + action;
	}

	public static int sliderButton(int k, int pos) {
		return k >= DEVICE_WIDGET ? DEVICE_SLIDER + (k - DEVICE_WIDGET) * 32 + pos : SLIDER_SET + k * 32 + pos;
	}

	public static int focusButton(int k) { return k >= DEVICE_WIDGET ? DEVICE_FOCUS + k - DEVICE_WIDGET : FOCUS + k; }

	/** What a tile shows. */
	public static final int K_DEVICE = 0, K_CLOCK = 1, K_WEATHER = 2, K_SWITCH = 3, K_BUTTON = 4, K_SLIDER = 5, K_MEDIA = 6;

	// per tile: index + 1 (0 = empty), type, on, room, number, detail, extra, kind, extra2
	//   thermostat: detail = room temperature, extra = target * 10 + mode
	//   slider: detail = value, extra = min, extra2 = max     media: on = playing, detail = volume
	//   weather: detail = 0 clear / 1 rain / 2 thunder / 3 no sky, extra = 1 by day   clock: detail = day number
	public static final int FIELDS = 10;
	private static final int F_PAGE = TILES * FIELDS;
	private static final int F_PAGES = F_PAGE + 1;
	private static final int F_ROOM = F_PAGE + 2;
	private static final int F_MASK = F_PAGE + 3;
	private static final int F_ON = F_PAGE + 4;
	private static final int F_TOTAL = F_PAGE + 5;
	private static final int F_MINUTE = F_PAGE + 6;
	private static final int F_LINKED = F_PAGE + 7;
	private static final int F_CONTROL = F_PAGE + 8;
	private static final int F_TEMP = F_PAGE + 9;
	private static final int F_TIMESRC = F_PAGE + 10;
	private static final int F_24H = F_PAGE + 11;
	private static final int F_WALL = F_PAGE + 12;
	private static final int F_SHOWCLOCK = F_PAGE + 13;
	private static final int F_SHOWWEATHER = F_PAGE + 14;
	private static final int F_FOCUS = F_PAGE + 15;
	private static final int F_PICKED = F_PAGE + 16;
	private static final int F_CARRY = F_PAGE + 17;
	private static final int F_HIDDEN = F_PAGE + 18;
	private static final int NAMES = F_PAGE + 19;
	private static final int UNITS = NAMES + TILES * NameCodec.LEN;
	private static final int FOCUS_TITLE = UNITS + TILES * CustomWidget.MAX_UNIT;
	private static final int FOCUS_ARTIST = FOCUS_TITLE + CustomWidget.MAX_TEXT;
	private static final int ROOM_NAMES = FOCUS_ARTIST + CustomWidget.MAX_TEXT;
	private static final int APPS = ROOM_NAMES + SmartHomeServerBlockEntity.ROOMS * NameCodec.LEN;
	private static final int APP_FACE = APPS, APP_STATE = APPS + 1, APP_SECONDS = APPS + 2, APP_ALARM = APPS + 3,
		APP_ALARM_ON = APPS + 4, APP_RINGING = APPS + 5, APP_DAY = APPS + 6, APP_WEATHER = APPS + 7, APP_DAYLIGHT = APPS + 8;
	private static final int APP_DOORBELL = APPS + 9;
	private static final int NOTE_TEXT = APPS + 10;
	private static final int ICONS = NOTE_TEXT + HomeApps.NOTES * HomeApps.NOTE_LEN;
	private static final int SIZE = ICONS + TILES;

	private final PropertyDelegate data = new ArrayPropertyDelegate(SIZE);
	private final int[] tileKind = new int[TILES];
	private final int[] tileIdx = new int[TILES];
	private final String homeName;
	@Nullable
	private final HomeViewBlockEntity be;
	private int page;
	private int room = -1;
	private int focus = -1;
	private boolean editing;
	private final String[] tileKey = new String[TILES];
	@Nullable
	private String pickedKey;

	/** One tile before it is written into the properties. */
	private record Tile(int kind, int index, int type, boolean on, int room, int number, int detail, int extra, int extra2,
	                    String name, String unit, String key, boolean hidden) {}

	/** Switches, buttons, motion sensors and dimmers are hidden until somebody shows them. */
	private static boolean hiddenByDefault(Tile t) {
		return t.kind() == K_DEVICE && DeviceType.byOrdinal(t.type()).isSource() && DeviceType.byOrdinal(t.type()) != DeviceType.DOORBELL;
	}

	/** Client side. */
	public HomeViewScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, inventory, (HomeViewBlockEntity) null, buf.readString(SmartHomeServerBlockEntity.MAX_NAME + 8));
	}

	public HomeViewScreenHandler(int syncId, PlayerInventory inventory, HomeViewBlockEntity be) {
		this(syncId, inventory, be, "");
	}

	private HomeViewScreenHandler(int syncId, PlayerInventory inventory, @Nullable HomeViewBlockEntity be, String homeName) {
		super(ModScreenHandlers.HOME_VIEW, syncId);
		this.be = be;
		this.homeName = homeName;
		addProperties(data);
		refresh();
	}

	public String homeName() { return homeName; }
	public int tileIndex(int tile) { return data.get(tile * FIELDS); }
	public DeviceType tileType(int tile) { return DeviceType.byOrdinal(data.get(tile * FIELDS + 1)); }
	public boolean tileOn(int tile) { return data.get(tile * FIELDS + 2) != 0; }
	public int tileRoom(int tile) { return data.get(tile * FIELDS + 3); }
	public int tileNumber(int tile) { return data.get(tile * FIELDS + 4); }
	public int tileDetail(int tile) { return data.get(tile * FIELDS + 5); }
	public int tileExtra(int tile) { return data.get(tile * FIELDS + 6); }
	public int tileKind(int tile) { return data.get(tile * FIELDS + 7); }
	public int tileExtra2(int tile) { return data.get(tile * FIELDS + 8); }
	public boolean tileHidden(int tile) { return data.get(tile * FIELDS + 9) != 0; }
	/** How many tiles this view hides. */
	public int hiddenCount() { return data.get(F_HIDDEN); }
	/** The room's custom name, or "" for the default. */
	public String customRoomName(int room) { return NameCodec.read(data, ROOM_NAMES + room * NameCodec.LEN); }
	/** The custom display name (widgets: their label), or "" for the default. */
	public String tileName(int tile) { return NameCodec.read(data, NAMES + tile * NameCodec.LEN); }
	public String tileUnit(int tile) { return NameCodec.read(data, UNITS + tile * CustomWidget.MAX_UNIT, CustomWidget.MAX_UNIT); }
	/** Details of the widget the player opened last (media title and artist). */
	public int focusWidget() { return data.get(F_FOCUS) - 1; }
	public String focusTitle() { return NameCodec.read(data, FOCUS_TITLE, CustomWidget.MAX_TEXT); }
	public String focusArtist() { return NameCodec.read(data, FOCUS_ARTIST, CustomWidget.MAX_TEXT); }
	public boolean timeServer() { return data.get(F_TIMESRC) != 0; }
	public boolean twentyFour() { return data.get(F_24H) != 0; }
	public int wallpaper() { return data.get(F_WALL); }
	public boolean showClock() { return data.get(F_SHOWCLOCK) != 0; }
	public boolean showWeather() { return data.get(F_SHOWWEATHER) != 0; }
	/** The page position of the tile that was picked up to move (-1: none here), and whether one is being carried. */
	public int pickedTile() { return data.get(F_PICKED) - 1; }
	public boolean carrying() { return data.get(F_CARRY) != 0; }
	public int page() { return data.get(F_PAGE); }
	public int pages() { return data.get(F_PAGES); }
	/** -1 for all rooms. */
	public int room() { return data.get(F_ROOM) - 1; }
	public boolean roomHasDevices(int room) { return (data.get(F_MASK) & (1 << room)) != 0; }
	public int devicesOn() { return data.get(F_ON); }
	public int total() { return data.get(F_TOTAL); }
	public int minuteOfDay() { return data.get(F_MINUTE); }
	public boolean linked() { return data.get(F_LINKED) != 0; }
	public boolean canControl() { return data.get(F_CONTROL) != 0; }
	/** The first thermostat's room temperature, or -100. */
	public int temperature() { return data.get(F_TEMP); }

	public int face() { return data.get(APP_FACE); }
	public int timerState() { return data.get(APP_STATE); }
	public int timerSeconds() { return data.get(APP_SECONDS); }
	public int alarmMinute() { return data.get(APP_ALARM); }
	public boolean alarmOn() { return data.get(APP_ALARM_ON) != 0; }
	public int ringing() { return data.get(APP_RINGING); }
	public int day() { return data.get(APP_DAY); }
	/** 0 clear, 1 rain, 2 thunder, 3 no sky. */
	public int weather() { return data.get(APP_WEATHER); }
	public boolean daylight() { return data.get(APP_DAYLIGHT) != 0; }
	public boolean doorbellRinging() { return data.get(APP_DOORBELL) != 0; }
	/** The raw item id of a computer device's icon. */
	public int tileIcon(int tile) { return data.get(ICONS + tile) & 0xFFFF; }
	public String note(int i) { return NameCodec.read(data, NOTE_TEXT + i * HomeApps.NOTE_LEN, HomeApps.NOTE_LEN); }

	private static int weatherCode(World world) {
		return !world.getDimension().hasSkyLight() ? 3 : world.isThundering() ? 2 : world.isRaining() ? 1 : 0;
	}

	private static boolean isDaylight(World world) { return Math.floorMod(world.getTimeOfDay(), 24000L) < 12500; }

	private static int dayNumber(World world) { return (int) Math.min(30000, world.getTimeOfDay() / 24000L + 1); }

	private void refreshApps(World world) {
		HomeApps apps = be.apps();
		data.set(APP_FACE, apps.face);
		data.set(APP_STATE, apps.timerState);
		data.set(APP_SECONDS, apps.secondsLeft(world.getTime()));
		data.set(APP_ALARM, apps.alarmMinute);
		data.set(APP_ALARM_ON, apps.alarmOn ? 1 : 0);
		data.set(APP_RINGING, apps.ringing);
		data.set(APP_DAY, dayNumber(world));
		data.set(APP_WEATHER, weatherCode(world));
		data.set(APP_DAYLIGHT, isDaylight(world) ? 1 : 0);
		SmartHomeServerBlockEntity home = be.server();
		data.set(APP_DOORBELL, home != null && home.ringingDoorbell() >= 0 ? 1 : 0);
		for (int i = 0; i < HomeApps.NOTES; i++) NameCodec.write(data, NOTE_TEXT + i * HomeApps.NOTE_LEN, apps.notes[i], HomeApps.NOTE_LEN);
	}

	private void refresh() {
		SmartHomeServerBlockEntity server = be == null ? null : be.server();
		data.set(F_LINKED, server == null ? 0 : 1);
		if (be == null || be.getWorld() == null) return;
		World world = be.getWorld();
		data.set(F_TIMESRC, be.isServerTime() ? 1 : 0);
		data.set(F_24H, be.isTwentyFourHour() ? 1 : 0);
		data.set(F_WALL, be.getWallpaper());
		data.set(F_SHOWCLOCK, be.showsClock() ? 1 : 0);
		data.set(F_SHOWWEATHER, be.showsWeather() ? 1 : 0);
		data.set(F_MINUTE, be.isServerTime() ? ClockTime.serverMinute() : ClockTime.fromGameTicks(world.getTimeOfDay()));
		refreshApps(world);
		for (int r = 0; r < SmartHomeServerBlockEntity.ROOMS; r++) {
			NameCodec.write(data, ROOM_NAMES + r * NameCodec.LEN, server == null ? "" : server.roomName(r));
		}
		if (server == null) {
			data.set(F_HIDDEN, 0);
			for (int i = 0; i < F_MINUTE; i++) data.set(i, 0);
			for (int t = 0; t < TILES; t++) {
				NameCodec.write(data, NAMES + t * NameCodec.LEN, "");
				NameCodec.write(data, UNITS + t * CustomWidget.MAX_UNIT, "", CustomWidget.MAX_UNIT);
			}
			return;
		}
		List<Tile> all = buildAll(server, world);
		int mask = 0, on = 0, deviceCount = 0;
		for (var e : server.entries()) {
			deviceCount++;
			if (e.on() && e.type().kind == DeviceType.Kind.POWER) on++;
		}
		int hiddenCount = 0;
		for (Tile t : all) {
			if (t.hidden()) hiddenCount++;
			if (t.kind() != K_CLOCK && t.kind() != K_WEATHER && (editing || !t.hidden())) mask |= 1 << t.room();
		}
		if (room >= 0 && (mask & (1 << room)) == 0) room = -1;
		List<Tile> shown = new ArrayList<>();
		for (Tile t : all) {
			if (t.hidden() && !editing) continue;
			boolean builtIn = t.kind() == K_CLOCK || t.kind() == K_WEATHER;
			if (room < 0 || (!builtIn && t.room() == room)) shown.add(t);
		}
		int pages = Math.max(1, (shown.size() + TILES - 1) / TILES);
		page = Math.max(0, Math.min(pages - 1, page));
		for (int t = 0; t < TILES; t++) {
			int i = page * TILES + t;
			Tile e = i < shown.size() ? shown.get(i) : null;
			tileKey[t] = e == null ? null : e.key();
			tileKind[t] = e == null ? -1 : e.kind();
			tileIdx[t] = e == null ? -1 : e.index();
			int b = t * FIELDS;
			data.set(b, e == null ? 0 : e.index() + 1);
			data.set(b + 1, e == null ? 0 : e.type());
			data.set(b + 2, e != null && e.on() ? 1 : 0);
			data.set(b + 3, e == null ? 0 : e.room());
			data.set(b + 4, e == null ? 0 : e.number());
			data.set(b + 5, e == null ? -100 : e.detail());
			data.set(b + 6, e == null ? 0 : e.extra());
			data.set(b + 7, e == null ? 0 : e.kind());
			data.set(b + 8, e == null ? 0 : e.extra2());
			data.set(b + 9, e != null && e.hidden() ? 1 : 0);
			SmartComputerBlockEntity computer = e != null && e.index() >= DEVICE_WIDGET ? server.computer(e.index() - DEVICE_WIDGET) : null;
			data.set(ICONS + t, computer == null ? 0 : net.minecraft.registry.Registries.ITEM.getRawId(computer.iconItem()));
			NameCodec.write(data, NAMES + t * NameCodec.LEN, e == null ? "" : e.name());
			NameCodec.write(data, UNITS + t * CustomWidget.MAX_UNIT, e == null ? "" : e.unit(), CustomWidget.MAX_UNIT);
		}
		CustomWidget focused = server.widgetAt(focus);
		data.set(F_FOCUS, focused == null ? 0 : focus + 1);
		NameCodec.write(data, FOCUS_TITLE, focused == null ? "" : focused.title, CustomWidget.MAX_TEXT);
		NameCodec.write(data, FOCUS_ARTIST, focused == null ? "" : focused.artist, CustomWidget.MAX_TEXT);
		int pickedPos = -1;
		for (int t = 0; t < TILES; t++) if (pickedKey != null && pickedKey.equals(tileKey[t])) pickedPos = t;
		data.set(F_PICKED, pickedPos + 1);
		data.set(F_CARRY, pickedKey != null ? 1 : 0);
		data.set(F_PAGE, page);
		data.set(F_PAGES, pages);
		data.set(F_ROOM, room + 1);
		data.set(F_MASK, mask);
		data.set(F_ON, on);
		data.set(F_TOTAL, deviceCount);
		data.set(F_TEMP, server.temperature());
		data.set(F_HIDDEN, hiddenCount);
	}

	/** Every tile in this view's order (clock and weather, devices, computer widgets; new ones go last). */
	private List<Tile> buildAll(SmartHomeServerBlockEntity server, World world) {
		List<Tile> all = new ArrayList<>();
		if (be.showsClock()) {
			all.add(new Tile(K_CLOCK, 0, 0, false, 0, 0, dayNumber(world), 0, 0, "", "", "clock", false));
		}
		if (be.showsWeather()) {
			int code = weatherCode(world);
			boolean day = isDaylight(world);
			all.add(new Tile(K_WEATHER, 0, 0, false, 0, 0, code, day ? 1 : 0, 0, "", "", "weather", false));
		}
		for (var e : server.entries()) {
			String key = "d" + server.devices().get(e.index()).pos.asLong();
			SmartComputerBlockEntity computer = server.computer(e.index());
			if (computer != null) {
				CustomWidget w = computer.widget();
				all.add(new Tile(K_SWITCH + w.kind.ordinal(), DEVICE_WIDGET + e.index(), e.type().ordinal(), computer.isOn(), e.room(),
					e.number(), w.value, w.min, w.max, e.name(), w.unit, key, false));
				continue;
			}
			all.add(new Tile(K_DEVICE, e.index(), e.type().ordinal(), e.on(), e.room(), e.number(), e.detail(), e.extra(), 0, e.name(), "", key, false));
		}
		List<CustomWidget> widgets = server.widgets();
		for (int k = 0; k < widgets.size(); k++) {
			CustomWidget w = widgets.get(k);
			all.add(new Tile(K_SWITCH + w.kind.ordinal(), k, 0, w.on, w.room, 0, w.value, w.min, w.max, w.label, w.unit, "w" + w.id, false));
		}
		all.replaceAll(t -> t.kind() == K_CLOCK || t.kind() == K_WEATHER ? t
			: new Tile(t.kind(), t.index(), t.type(), t.on(), t.room(), t.number(), t.detail(), t.extra(), t.extra2(),
				t.name(), t.unit(), t.key(), be.isHidden(t.key(), hiddenByDefault(t))));
		List<String> order = be.order();
		all.sort(java.util.Comparator.comparingInt(t -> {
			int i = order.indexOf(t.key());
			return i < 0 ? Integer.MAX_VALUE : i;
		}));
		return all;
	}

	/** Hides the tile shown at position t, or shows it again. Clock and weather have their own settings. */
	private boolean toggleHidden(SmartHomeServerBlockEntity server, int t) {
		String key = tileKey[t];
		if (key == null || tileKind[t] == K_CLOCK || tileKind[t] == K_WEATHER || be.getWorld() == null) return false;
		for (Tile tile : buildAll(server, be.getWorld())) {
			if (!tile.key().equals(key)) continue;
			be.setHidden(key, !tile.hidden(), hiddenByDefault(tile));
			return true;
		}
		return false;
	}

	/** PICK / DROP / MOVE_END / CANCEL_MOVE. */
	private boolean rearrange(SmartHomeServerBlockEntity server, int id) {
		if (id == CANCEL_MOVE) {
			pickedKey = null;
			return true;
		}
		if (id >= PICK && id < PICK + TILES) {
			String key = tileKey[id - PICK];
			if (key == null) return false;
			pickedKey = key.equals(pickedKey) ? null : key;
			return true;
		}
		if (pickedKey == null || be.getWorld() == null) return false;
		List<String> keys = new ArrayList<>();
		for (Tile t : buildAll(server, be.getWorld())) keys.add(t.key());
		int from = keys.indexOf(pickedKey);
		if (from < 0) {
			pickedKey = null;
			return false;
		}
		if (id == MOVE_END) {
			keys.add(keys.remove(from));
		} else if (id >= DROP && id < DROP + TILES) {
			String target = tileKey[id - DROP];
			int to = target == null ? -1 : keys.indexOf(target);
			if (to < 0) return false;
			java.util.Collections.swap(keys, from, to);
		} else {
			return false;
		}
		be.setOrder(keys);
		pickedKey = null;
		return true;
	}

	/** Whether the player on this client may use the controls. Set by the server in refresh via the player. */
	private void updateControl(PlayerEntity player) {
		SmartHomeServerBlockEntity server = be == null ? null : be.server();
		data.set(F_CONTROL, server != null && server.canControl(player) ? 1 : 0);
	}

	@Override
	public void sendContentUpdates() {
		refresh();
		super.sendContentUpdates();
	}

	/** Renames a device (sent by the screen as a packet). A blank name restores the default. */
	public void rename(PlayerEntity player, int deviceIndex, String name) {
		SmartHomeServerBlockEntity server = be == null ? null : be.server();
		if (server == null) return;
		if (!server.canControl(player)) {
			player.sendMessage(Text.translatable("message.cc_furniture.home_no_access"), true);
			return;
		}
		server.setName(deviceIndex, name);
		sendContentUpdates();
	}

	/** Writes a note (sent by the screen as a packet). */
	public void setNote(PlayerEntity player, int index, String text) {
		if (be == null) return;
		SmartHomeServerBlockEntity server = be.server();
		if (server != null && denied(server, player)) return;
		if (!be.apps().setNote(index, text)) return;
		be.appsChanged();
		sendContentUpdates();
	}

	/** Face, timer, alarm and note buttons. They belong to this view, so they work without the server too. */
	private boolean appClick(PlayerEntity player, int id) {
		HomeApps apps = be.apps();
		if (be.getWorld() == null) return false;
		// anybody may silence it
		if (id == APP + A_STOP) apps.stopRinging();
		else {
			SmartHomeServerBlockEntity server = be.server();
			if (server != null && denied(server, player)) return false;
			long now = be.getWorld().getTime();
			if (id >= FACE && id < FACE + HomeApps.FACES) apps.face = id - FACE;
			else if (id >= NOTE_DELETE && id < NOTE_DELETE + HomeApps.NOTES) apps.setNote(id - NOTE_DELETE, "");
			else switch (id - APP) {
				case A_MINUTE_DOWN -> apps.adjustTimer(-60);
				case A_MINUTE_UP -> apps.adjustTimer(60);
				case A_SECONDS_DOWN -> apps.adjustTimer(-10);
				case A_SECONDS_UP -> apps.adjustTimer(10);
				case A_START -> apps.startPause(now);
				case A_RESET -> apps.resetTimer();
				case A_ALARM_HOUR_DOWN -> apps.adjustAlarm(-60);
				case A_ALARM_HOUR_UP -> apps.adjustAlarm(60);
				case A_ALARM_MIN_DOWN -> apps.adjustAlarm(-1);
				case A_ALARM_MIN_UP -> apps.adjustAlarm(1);
				case A_ALARM_TOGGLE -> apps.toggleAlarm();
				default -> { return false; }
			}
		}
		be.appsChanged();
		sendContentUpdates();
		return true;
	}

	private boolean denied(SmartHomeServerBlockEntity server, PlayerEntity player) {
		if (server.canControl(player)) return false;
		player.sendMessage(Text.translatable("message.cc_furniture.home_no_access"), true);
		return true;
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (be == null) return false;
		if (id >= FACE && id < NOTE_DELETE + HomeApps.NOTES) return appClick(player, id);
		SmartHomeServerBlockEntity server = be.server();
		// this view's own settings
		if (id >= TIME_GAME && id < WALLPAPER + Wallpapers.COUNT) {
			if (server != null && denied(server, player)) return false;
			if (id == TIME_GAME) be.setServerTime(false);
			else if (id == TIME_SERVER) be.setServerTime(true);
			else if (id == FORMAT_12) be.setTwentyFourHour(false);
			else if (id == FORMAT_24) be.setTwentyFourHour(true);
			else if (id == SHOW_CLOCK) be.setShowClock(!be.showsClock());
			else if (id == SHOW_WEATHER) be.setShowWeather(!be.showsWeather());
			else if (id >= WALLPAPER) be.setWallpaper(id - WALLPAPER);
			else return false;
			sendContentUpdates();
			return true;
		}
		if (server == null) return false;
		updateControl(player);
		if (id == CAMERAS || id >= CAMERA && id < CAMERA + TILES) {
			if (denied(server, player)) return false;
			int device = -1;
			if (id != CAMERAS) {
				if (tileKind[id - CAMERA] != K_DEVICE) return false;
				device = tileIdx[id - CAMERA];
			}
			if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) com.ccfurniture.smarthome.CameraNetworking.open(sp, server, device);
			return true;
		}
		if (id >= LOCK && id < LOCK + TILES) {
			if (denied(server, player) || tileKind[id - LOCK] != K_DEVICE || !server.toggleLocked(tileIdx[id - LOCK])) return false;
			sendContentUpdates();
			return true;
		}
		if (id == DOORBELL_VIEW) {
			if (denied(server, player) || server.ringingDoorbell() < 0) return false;
			if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
				com.ccfurniture.smarthome.CameraNetworking.open(sp, server, server.ringingDoorbell());
			}
			return true;
		}
		if (id == PREV) page--;
		else if (id == NEXT) page++;
		else if (id >= ROOM && id <= ROOM + SmartHomeServerBlockEntity.ROOMS) room = id - ROOM - 1;
		else if (id >= FOCUS && id < FOCUS + SmartHomeServerBlockEntity.MAX_WIDGETS) focus = id - FOCUS;
		else if (id >= DEVICE_FOCUS && id < DEVICE_FOCUS + DEVICE_WIDGET) focus = DEVICE_WIDGET + id - DEVICE_FOCUS;
		else if (id >= DEVICE_BUTTON && id < DEVICE_BUTTON + DEVICE_WIDGET * 16) {
			if (denied(server, player)) return false;
			if (!server.widgetAction(DEVICE_WIDGET + (id - DEVICE_BUTTON) / 16, (id - DEVICE_BUTTON) % 16)) return false;
		} else if (id >= DEVICE_SLIDER && id < DEVICE_SLIDER + DEVICE_WIDGET * 32) {
			if (denied(server, player)) return false;
			if (!server.widgetSet(DEVICE_WIDGET + (id - DEVICE_SLIDER) / 32, (id - DEVICE_SLIDER) % 32)) return false;
		}
		else if (id == EDIT_ON || id == EDIT_OFF) editing = id == EDIT_ON;
		else if (id >= HIDE && id < HIDE + TILES) {
			if (denied(server, player)) return false;
			if (!toggleHidden(server, id - HIDE)) return false;
		}
		else if (id >= PICK && id <= CANCEL_MOVE && (id < PICK + TILES || id >= DROP && id < DROP + TILES || id >= MOVE_END)) {
			if (denied(server, player)) return false;
			if (!rearrange(server, id)) return false;
		}
		else if (id >= WIDGET && id < WIDGET + SmartHomeServerBlockEntity.MAX_WIDGETS * 16) {
			if (denied(server, player)) return false;
			if (!server.widgetAction((id - WIDGET) / 16, (id - WIDGET) % 16)) return false;
		} else if (id >= SLIDER_SET && id < SLIDER_SET + SmartHomeServerBlockEntity.MAX_WIDGETS * 32) {
			if (denied(server, player)) return false;
			if (!server.widgetSet((id - SLIDER_SET) / 32, (id - SLIDER_SET) % 32)) return false;
		} else if (id >= 0 && id < TILES || id >= SCENE && id < SCENE + Scene.values().length
			|| id >= BRIGHTNESS && id < BRIGHTNESS + TILES || id >= COLOR && id < COLOR + TILES
			|| id >= THERMOSTAT && id < THERMOSTAT + DEVICE_WIDGET * 8) {
			if (denied(server, player)) return false;
			if (id >= THERMOSTAT) {
				int index = (id - THERMOSTAT) / 8;
				int action = (id - THERMOSTAT) % 8;
				boolean done;
				if (action == T_DOWN) done = server.adjustTarget(index, -1);
				else if (action == T_UP) done = server.adjustTarget(index, 1);
				else if (action >= T_MODE && action < T_MODE + Climate.Mode.values().length) {
					done = server.setThermostatMode(index, Climate.Mode.values()[action - T_MODE]);
				} else done = false;
				if (!done) return false;
			} else if (id >= BRIGHTNESS && id < COLOR + TILES) {
				int tile = id % 10;
				if (tile >= TILES) return false;
				if (tileKind[tile] != K_DEVICE) return false;
				boolean done = id >= COLOR ? server.cycleColor(tileIdx[tile]) : server.cycleBrightness(tileIdx[tile]);
				if (!done) return false;
			} else if (id < TILES) {
				int kind = tileKind[id];
				if (kind == K_DEVICE) {
					String error = server.toggle(tileIdx[id]);
					if (error != null) player.sendMessage(Text.translatable(error), true);
				} else if (kind >= K_SWITCH && kind <= K_MEDIA) {
					if (!server.widgetAction(tileIdx[id], SmartHomeServerBlockEntity.A_PRIMARY)) return false;
				} else {
					return false;
				}
			} else {
				server.runScene(Scene.byOrdinal(id - SCENE));
			}
		} else {
			return false;
		}
		sendContentUpdates();
		return true;
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int slot) { return ItemStack.EMPTY; }

	@Override
	public boolean canUse(PlayerEntity player) {
		if (be == null) return true;
		if (be.isRemoved()) return false;
		updateControl(player);
		return player.squaredDistanceTo(be.getPos().getX() + 0.5, be.getPos().getY() + 0.5, be.getPos().getZ() + 0.5) <= 64.0;
	}
}
