package com.ccfurniture.screen;

import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
import com.ccfurniture.restaurant.KitchenOrder;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Staff view of the restaurant's tickets, ROWS per page. Each row shows the table, the order's age, up to LINES dishes
 * (the stack size is the quantity) and one button that moves it on. Button ids: PREV, NEXT, CLEAR_CALLS or a
 * ticket id (1000+).
 */
public class KitchenOrdersScreenHandler extends ScreenHandler {
	public static final int ROWS = 6;
	public static final int LINES = RestaurantServerBlockEntity.MAX_LINES;
	public static final int PREV = 1;
	public static final int NEXT = 2;
	public static final int CLEAR_CALLS = 3;
	public static final int MAX_CALLS = 8;

	// per row: id, table, status, age in seconds
	private static final int FIELDS = 4;
	private static final int PAGE = ROWS * FIELDS;
	private static final int PAGES = PAGE + 1;
	private static final int TOTAL = PAGE + 2;
	private static final int CALLS = PAGE + 3;

	private final PropertyDelegate data = new ArrayPropertyDelegate(CALLS + 1 + MAX_CALLS);
	private final SimpleInventory display = new SimpleInventory(ROWS * LINES);
	@Nullable
	private final RestaurantServerBlockEntity be;
	private final BlockPos anchor;
	private int page;

	/** Client side. */
	public KitchenOrdersScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, inventory, null, BlockPos.ORIGIN);
	}

	public KitchenOrdersScreenHandler(int syncId, PlayerInventory inventory, @Nullable RestaurantServerBlockEntity be,
	                                  BlockPos anchor) {
		super(ModScreenHandlers.KITCHEN_ORDERS, syncId);
		this.be = be;
		this.anchor = anchor;
		for (int r = 0; r < ROWS; r++) {
			for (int c = 0; c < LINES; c++) {
				addSlot(new DisplaySlot(display, r * LINES + c, 32 + c * 18, 29 + r * 22));
			}
		}
		addProperties(data);
		refresh();
	}

	public int rowId(int row) { return data.get(row * FIELDS); }
	public int rowTable(int row) { return data.get(row * FIELDS + 1); }
	public int rowStatus(int row) { return data.get(row * FIELDS + 2); }
	public int rowAge(int row) { return data.get(row * FIELDS + 3); }
	public int page() { return data.get(PAGES); }
	public int total() { return data.get(TOTAL); }
	public int pageCount() { return Math.max(1, (total() + ROWS - 1) / ROWS); }
	public int callCount() { return data.get(CALLS); }
	public int call(int i) { return data.get(CALLS + 1 + i); }

	private void refresh() {
		if (be == null) return;
		List<KitchenOrder> orders = be.orders();
		int pages = Math.max(1, (orders.size() + ROWS - 1) / ROWS);
		page = Math.max(0, Math.min(pages - 1, page));
		data.set(PAGES, page);
		data.set(TOTAL, Math.min(orders.size(), 32000));
		for (int r = 0; r < ROWS; r++) {
			int index = page * ROWS + r;
			KitchenOrder order = index < orders.size() ? orders.get(index) : null;
			data.set(r * FIELDS, order == null ? 0 : order.id);
			data.set(r * FIELDS + 1, order == null ? 0 : order.table);
			data.set(r * FIELDS + 2, order == null ? 0 : order.status);
			data.set(r * FIELDS + 3, order == null ? 0 : Math.min(be.ageSeconds(order), 32000));
			int line = 0;
			for (int i = 0; i < RestaurantServerBlockEntity.MENU && order != null; i++) {
				if (order.qty[i] > 0 && line < LINES) {
					ItemStack shown = be.dish(i).copy();
					if (shown.isEmpty()) shown = new ItemStack(Items.BARRIER);
					// the count is the quantity (stack sizes of 1 are still drawn as a number by the screen)
					shown.setCount(order.qty[i]);
					display.setStack(r * LINES + line, shown);
					line++;
				}
			}
			for (; line < LINES; line++) display.setStack(r * LINES + line, ItemStack.EMPTY);
		}
		List<Integer> calls = be.calls();
		data.set(CALLS, calls.size());
		for (int i = 0; i < MAX_CALLS; i++) data.set(CALLS + 1 + i, i < calls.size() ? calls.get(i) : 0);
	}

	@Override
	public void sendContentUpdates() {
		refresh();
		super.sendContentUpdates();
	}

	@Override
	public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
		// all slots are display only
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (be == null) return false;
		if (id == PREV) page--;
		else if (id == NEXT) page++;
		else if (id == CLEAR_CALLS) be.clearCalls();
		else if (id >= 1000) {
			// only tickets on this page can be moved on
			boolean visible = false;
			for (int r = 0; r < ROWS; r++) if (rowId(r) == id) visible = true;
			if (!visible || !be.advance(id)) return false;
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
		return be == null || (!be.isRemoved() && player.squaredDistanceTo(
			anchor.getX() + 0.5, anchor.getY() + 0.5, anchor.getZ() + 0.5) <= 64.0);
	}
}
