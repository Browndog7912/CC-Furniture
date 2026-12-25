package com.ccfurniture.screen;

import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.smarthome.DeviceType;
import com.ccfurniture.smarthome.Scene;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The owner's settings: the linked devices (ROWS per page) with a room button and an unlink button, guest access,
 * the two automations and the scenes. Button ids: GUESTS, MORNING, NIGHT, PREV, NEXT, ROOM + row, UNLINK + row,
 * SCENE + scene.
 */
public class SmartHomeServerScreenHandler extends ScreenHandler {
	public static final int ROWS = 6;
	public static final int GUESTS = 1;
	public static final int MORNING = 2;
	public static final int NIGHT = 3;
	public static final int PREV = 4;
	public static final int NEXT = 5;
	public static final int ROOM = 20;
	public static final int UNLINK = 30;
	public static final int SCENE = 40;

	public static final int FIELDS = 6; // index + 1, type, on, room, number, detail
	private static final int F_PAGE = ROWS * FIELDS;
	private static final int F_PAGES = F_PAGE + 1;
	private static final int F_GUESTS = F_PAGE + 2;
	private static final int F_MORNING = F_PAGE + 3;
	private static final int F_NIGHT = F_PAGE + 4;
	private static final int F_TOTAL = F_PAGE + 5;
	private static final int NAMES = F_PAGE + 6;
	private static final int SIZE = NAMES + ROWS * com.ccfurniture.smarthome.NameCodec.LEN;

	private final PropertyDelegate data = new ArrayPropertyDelegate(SIZE);
	private final int[] rowDevice = new int[ROWS];
	private final String homeName;
	@Nullable
	private final SmartHomeServerBlockEntity be;
	private int page;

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
	public int rowIndex(int row) { return data.get(row * FIELDS); }
	public DeviceType rowType(int row) { return DeviceType.byOrdinal(data.get(row * FIELDS + 1)); }
	public boolean rowOn(int row) { return data.get(row * FIELDS + 2) != 0; }
	public int rowRoom(int row) { return data.get(row * FIELDS + 3); }
	public int rowNumber(int row) { return data.get(row * FIELDS + 4); }
	public String rowName(int row) { return com.ccfurniture.smarthome.NameCodec.read(data, NAMES + row * com.ccfurniture.smarthome.NameCodec.LEN); }
	public int page() { return data.get(F_PAGE); }
	public int pages() { return data.get(F_PAGES); }
	public boolean guests() { return data.get(F_GUESTS) != 0; }
	public boolean autoMorning() { return data.get(F_MORNING) != 0; }
	public boolean autoNight() { return data.get(F_NIGHT) != 0; }
	public int total() { return data.get(F_TOTAL); }

	private void refresh() {
		if (be == null) return;
		List<SmartHomeServerBlockEntity.Entry> all = be.entries();
		int pages = Math.max(1, (all.size() + ROWS - 1) / ROWS);
		page = Math.max(0, Math.min(pages - 1, page));
		for (int r = 0; r < ROWS; r++) {
			int i = page * ROWS + r;
			var e = i < all.size() ? all.get(i) : null;
			rowDevice[r] = e == null ? -1 : e.index();
			data.set(r * FIELDS, e == null ? 0 : e.index() + 1);
			data.set(r * FIELDS + 1, e == null ? 0 : e.type().ordinal());
			data.set(r * FIELDS + 2, e != null && e.on() ? 1 : 0);
			data.set(r * FIELDS + 3, e == null ? 0 : e.room());
			data.set(r * FIELDS + 4, e == null ? 0 : e.number());
			data.set(r * FIELDS + 5, e == null ? -100 : e.detail());
			com.ccfurniture.smarthome.NameCodec.write(data, NAMES + r * com.ccfurniture.smarthome.NameCodec.LEN, e == null ? "" : e.name());
		}
		data.set(F_PAGE, page);
		data.set(F_PAGES, pages);
		data.set(F_GUESTS, be.guests() ? 1 : 0);
		data.set(F_MORNING, be.autoMorning() ? 1 : 0);
		data.set(F_NIGHT, be.autoNight() ? 1 : 0);
		data.set(F_TOTAL, all.size());
	}

	@Override
	public void sendContentUpdates() {
		refresh();
		super.sendContentUpdates();
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (be == null || !be.isOwner(player) && !player.isCreativeLevelTwoOp()) return false;
		if (id == GUESTS) be.setGuests(!be.guests());
		else if (id == MORNING) be.setAutoMorning(!be.autoMorning());
		else if (id == NIGHT) be.setAutoNight(!be.autoNight());
		else if (id == PREV) page--;
		else if (id == NEXT) page++;
		else if (id >= ROOM && id < ROOM + ROWS) {
			if (rowDevice[id - ROOM] >= 0) be.cycleRoom(rowDevice[id - ROOM]);
		} else if (id >= UNLINK && id < UNLINK + ROWS) {
			if (rowDevice[id - UNLINK] >= 0) be.removeDevice(rowDevice[id - UNLINK]);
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
