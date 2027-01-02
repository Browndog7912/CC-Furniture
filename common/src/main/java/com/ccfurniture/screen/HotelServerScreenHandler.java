package com.ccfurniture.screen;

import com.ccfurniture.blockentity.HotelServerBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.jetbrains.annotations.Nullable;

/** The owner's hotel settings. Click the currency slot with an item to change what guests pay in. */
public class HotelServerScreenHandler extends ScreenHandler {
	public static final int PRICE_DOWN_TEN = 0, PRICE_DOWN = 1, PRICE_UP = 2, PRICE_UP_TEN = 3;
	public static final int NIGHTS_DOWN = 4, NIGHTS_UP = 5, TERMINAL = 6, COLLECT = 7;
	public static final int INV_Y = 134;
	public static final int HEIGHT = INV_Y + 58 + 18 + 7;

	private final SimpleInventory display = new SimpleInventory(1);
	private final PropertyDelegate data = new ArrayPropertyDelegate(6);
	@Nullable
	private final HotelServerBlockEntity be;

	/** Client side. */
	public HotelServerScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, inventory, (HotelServerBlockEntity) null);
	}

	public HotelServerScreenHandler(int syncId, PlayerInventory inventory, @Nullable HotelServerBlockEntity be) {
		super(ModScreenHandlers.HOTEL_SERVER, syncId);
		this.be = be;
		addSlot(new DisplaySlot(display, 0, 62, 63));
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 9; c++) addSlot(new Slot(inventory, c + r * 9 + 9, 8 + c * 18, INV_Y + r * 18));
		}
		for (int c = 0; c < 9; c++) addSlot(new Slot(inventory, c, 8 + c * 18, INV_Y + 58));
		addProperties(data);
		refresh();
	}

	public int price() { return data.get(0); }
	public int maxNights() { return data.get(1); }
	public int earnings() { return data.get(2); }
	public boolean terminalOwnerOnly() { return data.get(3) != 0; }
	public int rooms() { return data.get(4); }
	public int occupied() { return data.get(5); }

	private void refresh() {
		if (be == null) return;
		display.setStack(0, be.getCurrency().copy());
		data.set(0, be.price());
		data.set(1, be.maxNights());
		data.set(2, Math.min(be.earnings(), 32000));
		data.set(3, be.terminalOwnerOnly() ? 1 : 0);
		int occupied = 0;
		var rooms = be.rooms();
		for (int room : rooms) if (be.booking(room) != null) occupied++;
		data.set(4, rooms.size());
		data.set(5, occupied);
	}

	@Override
	public void sendContentUpdates() {
		refresh();
		super.sendContentUpdates();
	}

	@Override
	public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
		if (slotIndex == 0) {
			ItemStack cursor = getCursorStack();
			if (be != null && actionType == SlotActionType.PICKUP && !cursor.isEmpty() && be.canManage(player)) {
				be.setCurrency(cursor);
				sendContentUpdates();
			}
			return;
		}
		super.onSlotClick(slotIndex, button, actionType, player);
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (be == null || !be.canManage(player)) return false;
		switch (id) {
			case PRICE_DOWN_TEN -> be.changePrice(-10);
			case PRICE_DOWN -> be.changePrice(-1);
			case PRICE_UP -> be.changePrice(1);
			case PRICE_UP_TEN -> be.changePrice(10);
			case NIGHTS_DOWN -> be.changeMaxNights(-1);
			case NIGHTS_UP -> be.changeMaxNights(1);
			case TERMINAL -> be.toggleTerminalOwnerOnly();
			case COLLECT -> be.collectEarnings(player);
			default -> { return false; }
		}
		sendContentUpdates();
		return true;
	}

	@Override
	public boolean canInsertIntoSlot(ItemStack stack, Slot slot) { return !(slot instanceof DisplaySlot); }

	@Override
	public ItemStack quickMove(PlayerEntity player, int slot) { return ItemStack.EMPTY; }

	@Override
	public boolean canUse(PlayerEntity player) {
		return be == null || (!be.isRemoved() && be.canManage(player) && player.squaredDistanceTo(
			be.getPos().getX() + 0.5, be.getPos().getY() + 0.5, be.getPos().getZ() + 0.5) <= 64.0);
	}
}
