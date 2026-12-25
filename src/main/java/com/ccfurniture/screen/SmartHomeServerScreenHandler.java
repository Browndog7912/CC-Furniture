package com.ccfurniture.screen;

import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.smarthome.DeviceType;
import com.ccfurniture.smarthome.LightGroup;
import com.ccfurniture.smarthome.NameCodec;
import com.ccfurniture.smarthome.Scene;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The owner's settings: three lists (ROWS per page) - the linked devices (room, unlink), the light groups (open, delete)
 * and the lights of one group (in / out) - plus guest access, the two automations and the scenes.
 * Button ids: GUESTS, MORNING, NIGHT, PREV, NEXT, TAB_*, NEW_GROUP, BACK, ROOM + row, UNLINK + row, SCENE + scene.
 * What ROOM and UNLINK do depends on the list that is shown.
 */
public class SmartHomeServerScreenHandler extends ScreenHandler {
	public static final int ROWS = 6;
	public static final int GUESTS = 1;
	public static final int MORNING = 2;
	public static final int NIGHT = 3;
	public static final int PREV = 4;
	public static final int NEXT = 5;
	public static final int TAB_DEVICES = 6;
	public static final int TAB_GROUPS = 7;
	public static final int NEW_GROUP = 8;
	public static final int BACK = 9;
	public static final int NEW_ROOM = 10;
	/** Next list: devices, groups, widgets, rules, rooms. */
	public static final int VIEW = 12;
	public static final int ROOM = 20;
	public static final int UNLINK = 30;
	public static final int SCENE = 40;

	public static final int MODE_DEVICES = 0, MODE_GROUPS = 1, MODE_MEMBERS = 2, MODE_WIDGETS = 3, MODE_RULES = 4, MODE_ROOMS = 5;

	public static final int FIELDS = 6; // index + 1, type, on (members: 0 free, 1 in this group, 2 in another), room, number, detail
	private static final int F_PAGE = ROWS * FIELDS;
	private static final int F_PAGES = F_PAGE + 1;
	private static final int F_GUESTS = F_PAGE + 2;
	private static final int F_MORNING = F_PAGE + 3;
	private static final int F_NIGHT = F_PAGE + 4;
	private static final int F_TOTAL = F_PAGE + 5;
	private static final int F_MODE = F_PAGE + 6;
	private static final int NAMES = F_PAGE + 7;
	private static final int SEL_NAME = NAMES + ROWS * NameCodec.LEN;
	private static final int TARGETS = SEL_NAME + NameCodec.LEN;
	private static final int ROOM_NAMES = TARGETS + ROWS * NameCodec.LEN;
	private static final int SIZE = ROOM_NAMES + SmartHomeServerBlockEntity.ROOMS * NameCodec.LEN;

	private final PropertyDelegate data = new ArrayPropertyDelegate(SIZE);
	private final int[] rowItem = new int[ROWS];
	private final String homeName;
	@Nullable
	private final SmartHomeServerBlockEntity be;
	private int page;
	private int mode = MODE_DEVICES;
	private int groupSel = -1;

	/** Client side. */
	public SmartHomeServerScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, (SmartHomeServerBlockEntity) null, buf.readString(SmartHomeServerBlockEntity.MAX_NAME + 8));
	}

	public SmartHomeServerScreenHandler(int syncId, PlayerInventory inventory, SmartHomeServerBlockEntity be) {
		this(syncId, be, be.homeName());
	}

	private SmartHomeServerScreenHandler(int syncId, @Nullable SmartHomeServerBlockEntity be, String homeName) {
		super(ModScreenHandlers.SMARTHOME_SERVER, syncId);
		this.be = be;
		this.homeName = homeName;
		addProperties(data);
		refresh();
	}

	public String homeName() { return homeName; }
	public int mode() { return data.get(F_MODE); }
	/** The name of the group whose lights are listed (members list). */
	public String selectedGroup() { return NameCodec.read(data, SEL_NAME); }
	public int rowIndex(int row) { return data.get(row * FIELDS); }
	public DeviceType rowType(int row) { return DeviceType.byOrdinal(data.get(row * FIELDS + 1)); }
	public boolean rowOn(int row) { return data.get(row * FIELDS + 2) != 0; }
	/** Members list: 0 free, 1 in this group, 2 in another group. */
	public int rowMembership(int row) { return data.get(row * FIELDS + 2); }
	public int rowRoom(int row) { return data.get(row * FIELDS + 3); }
	public int rowNumber(int row) { return data.get(row * FIELDS + 4); }
	/** Groups list: the number of lights. */
	public int rowCount(int row) { return data.get(row * FIELDS + 5); }
	/** Raw value of a row field (see FIELDS). */
	public int rowField(int row, int field) { return data.get(row * FIELDS + field); }
	/** Rules list: the name of what the row's device controls (a group's name, a device's custom name, or ""). */
	public String rowTarget(int row) { return NameCodec.read(data, TARGETS + row * NameCodec.LEN); }
	public String rowName(int row) { return NameCodec.read(data, NAMES + row * NameCodec.LEN); }
	/** The room's custom name, or "" for the default. */
	public String customRoomName(int room) { return NameCodec.read(data, ROOM_NAMES + room * NameCodec.LEN); }
	public int page() { return data.get(F_PAGE); }
	public int pages() { return data.get(F_PAGES); }
	public boolean guests() { return data.get(F_GUESTS) != 0; }
	public boolean autoMorning() { return data.get(F_MORNING) != 0; }
	public boolean autoNight() { return data.get(F_NIGHT) != 0; }
	public int total() { return data.get(F_TOTAL); }

	private void setRow(int r, int item, int type, int on, int room, int number, int detail, String name, String target) {
		rowItem[r] = item;
		data.set(r * FIELDS, item < 0 ? 0 : item + 1);
		data.set(r * FIELDS + 1, type);
		data.set(r * FIELDS + 2, on);
		data.set(r * FIELDS + 3, room);
		data.set(r * FIELDS + 4, number);
		data.set(r * FIELDS + 5, detail);
		NameCodec.write(data, NAMES + r * NameCodec.LEN, name);
		NameCodec.write(data, TARGETS + r * NameCodec.LEN, target);
	}

	private void refresh() {
		if (be == null) return;
		if (mode == MODE_MEMBERS && be.groupAt(groupSel) == null) mode = MODE_GROUPS;
		List<SmartHomeServerBlockEntity.Entry> entries = be.entries();
		// the rows of the shown list: [item, type, on, room, number, detail, name]
		List<Object[]> rows = new ArrayList<>();
		if (mode == MODE_DEVICES) {
			for (var e : entries) rows.add(new Object[]{e.index(), e.type().ordinal(), e.on() ? 1 : 0, e.room(), e.number(), e.detail(), e.name()});
		} else if (mode == MODE_GROUPS) {
			for (int g = 0; g < be.groups().size(); g++) {
				LightGroup group = be.groups().get(g);
				rows.add(new Object[]{g, DeviceType.CEILING_LIGHT.ordinal(), be.groupOn(g) ? 1 : 0, be.groupRoom(g), 0,
					be.memberDevices(g).size(), group.name});
			}
		} else if (mode == MODE_WIDGETS) {
			for (int k = 0; k < be.widgets().size(); k++) {
				var w = be.widgets().get(k);
				rows.add(new Object[]{k, w.kind.ordinal(), w.on ? 1 : 0, w.room, 0, w.value, w.label});
			}
		} else if (mode == MODE_ROOMS) {
			for (int room = 1; room < SmartHomeServerBlockEntity.ROOMS; room++) {
				if (!be.roomExists(room)) continue;
				int count = 0;
				for (var e : entries) if (e.room() == room) count++;
				rows.add(new Object[]{room, 0, 0, room, 0, count, be.roomName(room)});
			}
		} else if (mode == MODE_RULES) {
			for (var e : entries) {
				if (!e.type().isSource()) continue;
				int kind = be.targetKind(e.index());
				int target = be.targetIndex(e.index());
				int number = 0, targetType = 0;
				String targetName = "";
				if (kind == 2 && be.groupAt(target) != null) {
					targetName = be.groups().get(target).name;
				} else if (kind == 1) {
					for (var t : entries) {
						if (t.index() == target) { number = t.number(); targetType = t.type().ordinal(); targetName = t.name(); }
					}
				} else {
					kind = 0;
				}
				rows.add(new Object[]{e.index(), e.type().ordinal(), e.on() ? 1 : 0, kind, number, targetType, e.name(), targetName});
			}
		} else {
			for (var e : entries) {
				if (!e.type().isLight()) continue;
				int in = be.groupOfDevice(e.index());
				rows.add(new Object[]{e.index(), e.type().ordinal(), in < 0 ? 0 : in == groupSel ? 1 : 2, e.room(), e.number(), -100, e.name()});
			}
		}
		int pages = Math.max(1, (rows.size() + ROWS - 1) / ROWS);
		page = Math.max(0, Math.min(pages - 1, page));
		for (int r = 0; r < ROWS; r++) {
			int i = page * ROWS + r;
			if (i < rows.size()) {
				Object[] v = rows.get(i);
				setRow(r, (Integer) v[0], (Integer) v[1], (Integer) v[2], (Integer) v[3], (Integer) v[4], (Integer) v[5], (String) v[6],
					v.length > 7 ? (String) v[7] : "");
			} else {
				setRow(r, -1, 0, 0, 0, 0, -100, "", "");
			}
		}
		for (int room = 0; room < SmartHomeServerBlockEntity.ROOMS; room++) {
			NameCodec.write(data, ROOM_NAMES + room * NameCodec.LEN, be.roomName(room));
		}
		LightGroup sel = be.groupAt(groupSel);
		NameCodec.write(data, SEL_NAME, mode == MODE_MEMBERS && sel != null ? sel.name : "");
		data.set(F_MODE, mode);
		data.set(F_PAGE, page);
		data.set(F_PAGES, pages);
		data.set(F_GUESTS, be.guests() ? 1 : 0);
		data.set(F_MORNING, be.autoMorning() ? 1 : 0);
		data.set(F_NIGHT, be.autoNight() ? 1 : 0);
		data.set(F_TOTAL, entries.size());
	}

	@Override
	public void sendContentUpdates() {
		refresh();
		super.sendContentUpdates();
	}

	private boolean owns(PlayerEntity player) {
		return be != null && (be.isOwner(player) || player.isCreativeLevelTwoOp());
	}

	/** Renames a device (kind 0) or a light group (kind 1), widget (kind 2) or room (kind 3) of the row's list; sent by the screen as a packet. */
	public void rename(PlayerEntity player, int kind, int index, String name) {
		if (!owns(player)) return;
		if (kind == 0) be.setName(index, name);
		else if (kind == 1) be.renameGroup(index, name);
		else if (kind == 3) be.setRoomName(index, name);
		else if (kind == 2) {
			var w = be.widgetAt(index);
			if (w == null) return;
			be.setWidgetLabel(w, name);
		}
		else return;
		sendContentUpdates();
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (!owns(player)) return false;
		if (id == GUESTS) be.setGuests(!be.guests());
		else if (id == MORNING) be.setAutoMorning(!be.autoMorning());
		else if (id == NIGHT) be.setAutoNight(!be.autoNight());
		else if (id == PREV) page--;
		else if (id == NEXT) page++;
		else if (id == TAB_DEVICES) { mode = MODE_DEVICES; page = 0; }
		else if (id == TAB_GROUPS || id == BACK) { mode = MODE_GROUPS; page = 0; }
		else if (id == VIEW) {
			mode = mode == MODE_DEVICES ? MODE_GROUPS : mode == MODE_GROUPS || mode == MODE_MEMBERS ? MODE_WIDGETS
				: mode == MODE_WIDGETS ? MODE_RULES : mode == MODE_RULES ? MODE_ROOMS : MODE_DEVICES;
			page = 0;
		} else if (id == NEW_GROUP) {
			if (mode != MODE_GROUPS || be.createGroup("") < 0) return false;
		} else if (id == NEW_ROOM) {
			if (mode != MODE_ROOMS || be.addRoom("") < 0) return false;
			page = Integer.MAX_VALUE / ROWS;                 // the last page, where it appears (refresh clamps)
		} else if (id >= ROOM && id < ROOM + ROWS) {
			int item = rowItem[id - ROOM];
			if (item < 0) return false;
			if (mode == MODE_DEVICES) be.cycleRoom(item);
			else if (mode == MODE_GROUPS) { mode = MODE_MEMBERS; groupSel = item; page = 0; }
			else if (mode == MODE_WIDGETS) {
				var w = be.widgetAt(item);
				if (w == null) return false;
				be.setWidgetRoom(w, be.nextRoom(w.room));
			} else if (mode == MODE_RULES) be.cycleTarget(item);
			else if (mode != MODE_MEMBERS) return false;
			else if (!be.setMember(groupSel, item, be.groupOfDevice(item) != groupSel)) return false;
		} else if (id >= UNLINK && id < UNLINK + ROWS) {
			int item = rowItem[id - UNLINK];
			if (item < 0) return false;
			if (mode == MODE_DEVICES) be.removeDevice(item);
			else if (mode == MODE_GROUPS) be.deleteGroup(item);
			else if (mode == MODE_WIDGETS) {
				var w = be.widgetAt(item);
				if (w == null) return false;
				be.removeWidget(w.id);
			} else if (mode == MODE_RULES) be.setBinding(item, null, null);
			else if (mode == MODE_ROOMS) {
				if (item >= SmartHomeServerBlockEntity.BUILTIN_ROOMS) be.removeRoom(item);
				else be.setRoomName(item, "");
			}
			else return false;
		} else if (id >= SCENE && id < SCENE + Scene.values().length) {
			be.runScene(Scene.byOrdinal(id - SCENE));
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
		return be == null || (!be.isRemoved() && (be.isOwner(player) || player.isCreativeLevelTwoOp()) && be.isInReach(player));
	}
}
