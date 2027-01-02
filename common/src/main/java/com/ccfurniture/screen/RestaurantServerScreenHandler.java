package com.ccfurniture.screen;

import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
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

/**
 * The owner's settings: the menu (CELLS dishes per page, PAGES pages), each with a price and a category, the
 * currency and the earnings. Click a cell with an item on the cursor to set the dish (the item is not used up).
 * The buttons change the selected cell: id = cell * ACTIONS + action. Other ids: COLLECT, REROLL, PAGE_PREV, PAGE_NEXT
 * and the MAX_ ids for the most items in one order.
 */
public class RestaurantServerScreenHandler extends ScreenHandler {
	public static final int CELLS = 12;
	public static final int PAGES = RestaurantServerBlockEntity.MENU / CELLS;
	public static final int CURRENCY_SLOT = CELLS;
	public static final int[] DELTAS = {-10, -1, 1, 10};
	public static final int CLEAR = DELTAS.length;
	public static final int CATEGORY = DELTAS.length + 1;
	public static final int ACTIONS = DELTAS.length + 2;
	public static final int COLLECT = 100;
	public static final int REROLL = 101;
	public static final int PAGE_PREV = 102;
	public static final int PAGE_NEXT = 103;
	public static final int MAX_DOWN = 104, MAX_UP = 105, MAX_DOWN_TEN = 106, MAX_UP_TEN = 107;
	public static final int COLUMNS = 4;
	public static final int INV_Y = 176;
	public static final int HEIGHT = INV_Y + 58 + 18 + 7;

	// properties: price[12], category[12], earnings, page, max items
	private static final int PRICE = 0;
	private static final int CAT = CELLS;
	private static final int EARNINGS = CELLS * 2;
	private static final int PAGE = CELLS * 2 + 1;
	private static final int MAX_ITEMS = CELLS * 2 + 2;

	private final SimpleInventory display = new SimpleInventory(CELLS + 1);
	private final PropertyDelegate data = new ArrayPropertyDelegate(MAX_ITEMS + 1);
	@Nullable
	private final RestaurantServerBlockEntity be;
	private int page;

	/** Client side. */
	public RestaurantServerScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, inventory, (RestaurantServerBlockEntity) null);
	}

	public RestaurantServerScreenHandler(int syncId, PlayerInventory inventory, @Nullable RestaurantServerBlockEntity be) {
		super(ModScreenHandlers.RESTAURANT_SERVER, syncId);
		this.be = be;
		for (int i = 0; i < CELLS; i++) addSlot(new DisplaySlot(display, i, cellX(i) + 2, cellY(i) + 2));
		addSlot(new DisplaySlot(display, CELLS, 62, 141));
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 9; c++) addSlot(new Slot(inventory, c + r * 9 + 9, 8 + c * 18, INV_Y + r * 18));
		}
		for (int c = 0; c < 9; c++) addSlot(new Slot(inventory, c, 8 + c * 18, INV_Y + 58));
		addProperties(data);
		refresh();
	}

	public static int cellX(int cell) { return 5 + (cell % COLUMNS) * 42; }
	public static int cellY(int cell) { return 20 + (cell / COLUMNS) * 28; }

	public int price(int cell) { return data.get(PRICE + cell); }
	public int category(int cell) { return data.get(CAT + cell); }
	public int earnings() { return data.get(EARNINGS); }
	public int page() { return data.get(PAGE); }
	public int maxItems() { return data.get(MAX_ITEMS); }

	private void refresh() {
		if (be == null) return;
		for (int i = 0; i < CELLS; i++) {
			int dish = page * CELLS + i;
			display.setStack(i, be.dish(dish).copy());
			data.set(PRICE + i, be.price(dish));
			data.set(CAT + i, be.category(dish));
		}
		display.setStack(CELLS, be.getCurrency().copy());
		data.set(EARNINGS, Math.min(be.getEarnings(), 32000));
		data.set(PAGE, page);
		data.set(MAX_ITEMS, be.maxItems());
	}

	@Override
	public void sendContentUpdates() {
		refresh();
		super.sendContentUpdates();
	}

	@Override
	public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
		if (slotIndex >= 0 && slotIndex <= CURRENCY_SLOT) {
			ItemStack cursor = getCursorStack();
			if (be != null && actionType == SlotActionType.PICKUP && !cursor.isEmpty() && be.canManage(player)) {
				if (slotIndex == CURRENCY_SLOT) be.setCurrency(cursor);
				else be.setDish(page * CELLS + slotIndex, cursor);
				sendContentUpdates();
			}
			return;
		}
		super.onSlotClick(slotIndex, button, actionType, player);
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (be == null || !be.canManage(player)) return false;
		if (id == COLLECT) {
			be.collectEarnings(player);
		} else if (id == REROLL) {
			be.rerollPick();
		} else if (id == MAX_DOWN || id == MAX_DOWN_TEN) {
			be.changeMaxItems(id == MAX_DOWN ? -1 : -10);
		} else if (id == MAX_UP || id == MAX_UP_TEN) {
			be.changeMaxItems(id == MAX_UP ? 1 : 10);
		} else if (id == PAGE_PREV) {
			page = Math.max(0, page - 1);
		} else if (id == PAGE_NEXT) {
			page = Math.min(PAGES - 1, page + 1);
		} else if (id >= 0 && id < CELLS * ACTIONS) {
			int dish = page * CELLS + id / ACTIONS;
			int action = id % ACTIONS;
			if (action == CLEAR) be.clearEntry(dish);
			else if (action == CATEGORY) be.cycleCategory(dish);
			else be.changePrice(dish, DELTAS[action]);
		} else {
			return false;
		}
		sendContentUpdates();
		return true;
	}

	@Override
	public boolean canInsertIntoSlot(ItemStack stack, Slot slot) { return !(slot instanceof DisplaySlot); }

	@Override
	public ItemStack quickMove(PlayerEntity player, int slotIndex) { return ItemStack.EMPTY; }

	@Override
	public boolean canUse(PlayerEntity player) {
		return be == null || (!be.isRemoved() && be.canManage(player) && be.isInReach(player));
	}
}
