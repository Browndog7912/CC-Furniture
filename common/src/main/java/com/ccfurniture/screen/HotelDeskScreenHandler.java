package com.ccfurniture.screen;

import com.ccfurniture.blockentity.HotelDeskBlockEntity;
import com.ccfurniture.blockentity.HotelServerBlockEntity;
import com.ccfurniture.item.ModItems;
import com.ccfurniture.item.RoomCardItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Checking in and out. The kiosk offers free rooms, and the guest's own room once they have one. The POS terminal
 * shows every room and can check any of them out or make another card. Button ids: PREV, NEXT, NIGHTS_DOWN,
 * NIGHTS_UP, BOOK, CHECK_OUT, NEW_CARD, or ROOM + card index.
 */
public class HotelDeskScreenHandler extends ScreenHandler {
	public static final int ROOMS = 12;
	public static final int PREV = 1, NEXT = 2, NIGHTS_DOWN = 3, NIGHTS_UP = 4, BOOK = 5, CHECK_OUT = 6, NEW_CARD = 7, ROOM = 20;

	private static final int F_TERMINAL = 0, F_PRICE = 1, F_MAX_NIGHTS = 2, F_NIGHTS = 3, F_SELECTED = 4, F_PAGE = 5,
		F_PAGES = 6, F_MINE = 7, F_BUSY = 8, F_MINUTES = 9, F_ROOM = 10, F_TAKEN = F_ROOM + ROOMS;

	private final SimpleInventory display = new SimpleInventory(1);
	private final PropertyDelegate data = new ArrayPropertyDelegate(F_TAKEN + ROOMS);
	@Nullable
	private final HotelDeskBlockEntity desk;
	private final PlayerEntity user;
	private int nights = 1, selected, page;

	/** Client side. */
	public HotelDeskScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, inventory, (HotelDeskBlockEntity) null);
		data.set(F_TERMINAL, buf.readBoolean() ? 1 : 0);
	}

	public HotelDeskScreenHandler(int syncId, PlayerInventory inventory, @Nullable HotelDeskBlockEntity desk) {
		super(ModScreenHandlers.HOTEL_DESK, syncId);
		this.desk = desk;
		this.user = inventory.player;
		addSlot(new DisplaySlot(display, 0, -3000, -3000));
		addProperties(data);
		refresh();
	}

	public boolean terminal() { return data.get(F_TERMINAL) != 0; }
	public int price() { return data.get(F_PRICE); }
	public int maxNights() { return data.get(F_MAX_NIGHTS); }
	public int nights() { return data.get(F_NIGHTS); }
	/** The chosen room, or 0. */
	public int selected() { return data.get(F_SELECTED); }
	public int page() { return data.get(F_PAGE); }
	public int pages() { return data.get(F_PAGES); }
	/** The kiosk user's own room, or 0. */
	public int myRoom() { return data.get(F_MINE); }
	/** Whether the chosen room is taken, and how many minutes of the stay are left. */
	public boolean selectedTaken() { return data.get(F_BUSY) != 0; }
	public int minutesLeft() { return data.get(F_MINUTES); }
	public int roomAt(int i) { return data.get(F_ROOM + i); }
	public boolean takenAt(int i) { return data.get(F_TAKEN + i) != 0; }
	public ItemStack currency() { return slots.get(0).getStack(); }

	/** The kiosk user's room: rented here, or on a card they carry for a stay that is still running. */
	private int findMine(HotelServerBlockEntity hotel) {
		int rented = hotel.roomOf(user.getUuid());
		if (rented != 0) return rented;
		for (int i = 0; i < user.getInventory().size(); i++) {
			ItemStack stack = user.getInventory().getStack(i);
			if (!(stack.getItem() instanceof RoomCardItem)) continue;
			int room = RoomCardItem.room(stack, desk.getWorld(), hotel.getPos());
			var booking = room == 0 ? null : hotel.booking(room);
			if (booking != null && RoomCardItem.isFor(stack, booking.stay())) return room;
		}
		return 0;
	}

	private void refresh() {
		if (desk == null) return;
		boolean terminal = desk.isTerminal();
		data.set(F_TERMINAL, terminal ? 1 : 0);
		HotelServerBlockEntity hotel = desk.server();
		if (hotel == null) return;
		int mine = terminal ? 0 : findMine(hotel);
		List<Integer> rooms = hotel.rooms();
		if (!terminal) rooms.removeIf(r -> hotel.booking(r) != null);
		if (mine != 0) selected = mine;
		else if (!rooms.contains(selected)) selected = 0;
		int pages = Math.max(1, (rooms.size() + ROOMS - 1) / ROOMS);
		page = Math.max(0, Math.min(pages - 1, page));
		nights = Math.max(1, Math.min(hotel.maxNights(), nights));
		var booking = selected == 0 ? null : hotel.booking(selected);

		display.setStack(0, hotel.getCurrency().copy());
		data.set(F_PRICE, hotel.price());
		data.set(F_MAX_NIGHTS, hotel.maxNights());
		data.set(F_NIGHTS, nights);
		data.set(F_SELECTED, selected);
		data.set(F_PAGE, page);
		data.set(F_PAGES, pages);
		data.set(F_MINE, mine);
		data.set(F_BUSY, booking == null ? 0 : 1);
		data.set(F_MINUTES, booking == null ? 0
			: (int) Math.min(32000, (booking.until() - desk.getWorld().getTime() + 1199) / 1200));
		for (int i = 0; i < ROOMS; i++) {
			int index = page * ROOMS + i;
			int room = mine == 0 && index < rooms.size() ? rooms.get(index) : 0;
			data.set(F_ROOM + i, room);
			data.set(F_TAKEN + i, room != 0 && hotel.booking(room) != null ? 1 : 0);
		}
	}

	@Override
	public void sendContentUpdates() {
		refresh();
		super.sendContentUpdates();
	}

	@Override
	public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
		// display only
	}

	private static void say(PlayerEntity player, String key, Object... args) {
		player.sendMessage(Text.translatable(key, args), true);
	}

	private void giveCard(PlayerEntity player, HotelServerBlockEntity hotel, int room) {
		var booking = hotel.booking(room);
		if (booking == null) return;
		player.getInventory().offerOrDrop(RoomCardItem.create(ModItems.ROOM_CARD, desk.getWorld(), hotel.getPos(), room, booking.stay()));
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (desk == null) return false;
		HotelServerBlockEntity hotel = desk.server();
		if (hotel == null || desk.isTerminal() && !hotel.canUseTerminal(player)) return false;
		refresh();
		boolean terminal = desk.isTerminal();
		int mine = data.get(F_MINE);
		if (id == PREV) {
			page--;
		} else if (id == NEXT) {
			page++;
		} else if (id == NIGHTS_DOWN) {
			nights--;
		} else if (id == NIGHTS_UP) {
			nights++;
		} else if (id >= ROOM && id < ROOM + ROOMS) {
			int room = data.get(F_ROOM + id - ROOM);
			if (room != 0) selected = room;
		} else if (id == BOOK && selected != 0 && mine == 0) {
			switch (hotel.book(player, selected, nights, terminal ? null : player.getUuid())) {
				case OK -> {
					giveCard(player, hotel, selected);
					say(player, "message.cc_furniture.hotel_booked", selected);
				}
				case NOT_ENOUGH -> say(player, "message.cc_furniture.order_not_enough", hotel.getCurrency().getName());
				default -> say(player, "message.cc_furniture.hotel_room_taken");
			}
		} else if ((id == CHECK_OUT || id == NEW_CARD) && selected != 0 && (terminal || selected == mine)) {
			if (hotel.booking(selected) == null) return false;
			if (id == NEW_CARD) {
				giveCard(player, hotel, selected);
			} else {
				say(player, "message.cc_furniture.hotel_checked_out", selected);
				hotel.checkOut(selected);
				selected = 0;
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
		return desk == null || (!desk.isRemoved() && player.squaredDistanceTo(
			desk.getPos().getX() + 0.5, desk.getPos().getY() + 0.5, desk.getPos().getZ() + 0.5) <= 64.0);
	}
}
