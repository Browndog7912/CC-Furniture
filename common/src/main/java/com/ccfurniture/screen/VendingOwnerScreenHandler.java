package com.ccfurniture.screen;

import com.ccfurniture.blockentity.VendingMachineBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.jetbrains.annotations.Nullable;

/**
 * Owner GUI: stock (9 columns x 3), a row of price slots, a row of earnings (take only), player inventory.
 *
 * Clicking a price slot with an item on the cursor sets the currency without using the item up.
 * The price buttons send an id of column * ACTIONS + action.
 */
public class VendingOwnerScreenHandler extends ScreenHandler {
	private static final int PRODUCTS = VendingMachineBlockEntity.PRODUCTS;
	private static final int STOCK = VendingMachineBlockEntity.STOCK_SIZE;
	public static final int PRICE_START = STOCK;
	private static final int EARNINGS_START = PRICE_START + PRODUCTS;
	private static final int PLAYER_START = EARNINGS_START + VendingMachineBlockEntity.EARNINGS_SIZE;

	public static final int[] DELTAS = {-10, -1, 1, 10};
	public static final int CLEAR = DELTAS.length;
	public static final int ACTIONS = DELTAS.length + 1;

	public static final int STOCK_Y = 18;
	public static final int PRICE_Y = 76;
	public static final int EARNINGS_Y = 123;

	private final PropertyDelegate amounts;
	@Nullable
	private final VendingMachineBlockEntity be;

	/** Client side. */
	public VendingOwnerScreenHandler(int syncId, PlayerInventory playerInventory, PacketByteBuf buf) {
		this(syncId, playerInventory, (VendingMachineBlockEntity) null);
	}

	public VendingOwnerScreenHandler(int syncId, PlayerInventory playerInventory, @Nullable VendingMachineBlockEntity be) {
		super(ModScreenHandlers.VENDING_OWNER, syncId);
		this.be = be;
		Inventory stock = be == null ? new SimpleInventory(STOCK) : be.getStock();
		Inventory prices = be == null ? new SimpleInventory(PRODUCTS) : be.getPrices();
		Inventory earnings = be == null ? new SimpleInventory(VendingMachineBlockEntity.EARNINGS_SIZE) : be.getEarnings();
		this.amounts = be == null ? new ArrayPropertyDelegate(PRODUCTS) : new PropertyDelegate() {
			@Override
			public int get(int i) { return be.getAmount(i); }

			@Override
			public void set(int i, int value) {}

			@Override
			public int size() { return PRODUCTS; }
		};

		for (int r = 0; r < VendingMachineBlockEntity.ROWS; r++) {
			for (int c = 0; c < PRODUCTS; c++) {
				addSlot(new Slot(stock, r * PRODUCTS + c, 8 + c * 18, STOCK_Y + r * 18) {
					@Override
					public boolean canInsert(ItemStack stack) {
						return VendingMachineBlockEntity.columnAccepts(inventory, getIndex(), stack);
					}
				});
			}
		}
		for (int c = 0; c < PRODUCTS; c++) addSlot(new DisplaySlot(prices, c, 8 + c * 18, PRICE_Y));
		for (int c = 0; c < VendingMachineBlockEntity.EARNINGS_SIZE; c++) {
			addSlot(new Slot(earnings, c, 8 + c * 18, EARNINGS_Y) {
				@Override
				public boolean canInsert(ItemStack stack) { return false; }
			});
		}
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c + r * 9 + 9, 8 + c * 18, 154 + r * 18));
		}
		for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c, 8 + c * 18, 212));
		addProperties(amounts);
	}

	public int getAmount(int column) { return amounts.get(column); }

	@Override
	public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
		if (slotIndex >= PRICE_START && slotIndex < EARNINGS_START) {
			ItemStack cursor = getCursorStack();
			if (be != null && actionType == SlotActionType.PICKUP && !cursor.isEmpty() && be.isOwner(player)) {
				be.setCurrency(slotIndex - PRICE_START, cursor);
			}
			return;
		}
		super.onSlotClick(slotIndex, button, actionType, player);
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (be == null || !be.isOwner(player) || id < 0 || id >= PRODUCTS * ACTIONS) return false;
		int column = id / ACTIONS;
		int action = id % ACTIONS;
		if (action == CLEAR) be.clearPrice(column);
		else be.changeAmount(column, DELTAS[action]);
		sendContentUpdates();
		return true;
	}

	@Override
	public boolean canInsertIntoSlot(ItemStack stack, Slot slot) { return !(slot instanceof DisplaySlot); }

	@Override
	public ItemStack quickMove(PlayerEntity player, int slotIndex) {
		ItemStack result = ItemStack.EMPTY;
		Slot slot = slots.get(slotIndex);
		boolean priceSlot = slotIndex >= PRICE_START && slotIndex < EARNINGS_START;
		if (slot != null && slot.hasStack() && !priceSlot) {
			ItemStack original = slot.getStack();
			result = original.copy();
			if (slotIndex < PLAYER_START) {
				if (!insertItem(original, PLAYER_START, slots.size(), true)) return ItemStack.EMPTY;
			} else if (!insertItem(original, 0, STOCK, false)) {
				return ItemStack.EMPTY;
			}
			if (original.isEmpty()) slot.setStack(ItemStack.EMPTY);
			else slot.markDirty();
		}
		return result;
	}

	@Override
	public boolean canUse(PlayerEntity player) { return be == null || (be.isOwner(player) && be.isInReach(player)); }
}
