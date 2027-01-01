package com.ccfurniture.screen;

import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
import com.ccfurniture.blockentity.TableScreenBlockEntity;
import com.ccfurniture.restaurant.KitchenOrder;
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

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The customer's tablet. The server works out what is on screen (the tab, the page, six cards) and the client just
 * draws it. The basket lives in this handler only.
 *
 * Tabs: 0 recommended (today's pick first), 1 by price, 2-5 a category (entree, drinks, sides, dessert), 6 the basket.
 * Button ids: PREV, NEXT, CHECKOUT, CLEAR, STAFF, TAB + tab, ADD + dish, REMOVE + dish.
 */
public class TableOrderScreenHandler extends ScreenHandler {
	public static final int MENU = RestaurantServerBlockEntity.MENU;
	public static final int CARDS = 6;
	public static final int TABS = 7;
	public static final int BASKET_TAB = 6;
	public static final int PREV = 1;
	public static final int NEXT = 2;
	public static final int CHECKOUT = 3;
	public static final int CLEAR = 4;
	public static final int STAFF = 5;
	public static final int TAB = 10;
	public static final int ADD = 1000;
	public static final int REMOVE = 2000;
	public static final int ORDERS = 3;

	// slots: the six cards, today's pick, the currency (all display only, drawn by the screen)
	public static final int PICK_SLOT = CARDS;
	public static final int CURRENCY_SLOT = CARDS + 1;

	private static final int F_DISH = 0;
	private static final int F_PRICE = CARDS;
	private static final int F_QTY = CARDS * 2;
	private static final int F_PICK = CARDS * 3;
	private static final int F_PICK_PRICE = F_PICK + 1;
	private static final int F_TAB = F_PICK + 2;
	private static final int F_PAGE = F_PICK + 3;
	private static final int F_PAGES = F_PICK + 4;
	private static final int F_PLATES = F_PICK + 5;
	private static final int F_TOTAL = F_PICK + 6;
	private static final int F_TABLE = F_PICK + 7;
	private static final int F_LINKED = F_PICK + 8;
	private static final int F_ACTIVE = F_PICK + 9;
	private static final int F_ORDERS = F_PICK + 10; // ORDERS x (status + 1, plates, age)
	private static final int SIZE = F_ORDERS + ORDERS * 3;

	private final SimpleInventory display = new SimpleInventory(CARDS + 2);
	private final PropertyDelegate data = new ArrayPropertyDelegate(SIZE);
	private final int[] cart = new int[MENU];
	@Nullable
	private final TableScreenBlockEntity be;
	private int tab;
	private int page;

	/** Client side. */
	public TableOrderScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, inventory, (TableScreenBlockEntity) null);
	}

	public TableOrderScreenHandler(int syncId, PlayerInventory inventory, @Nullable TableScreenBlockEntity be) {
		super(ModScreenHandlers.TABLE_ORDER, syncId);
		this.be = be;
		// far outside the window: the screen draws the items itself
		for (int i = 0; i < CARDS + 2; i++) addSlot(new DisplaySlot(display, i, -3000, -3000));
		addProperties(data);
		refresh();
	}

	// ---- what the screen reads ----
	/** The menu index shown on a card, or -1 if the card is empty. */
	public int cardDish(int card) { return data.get(F_DISH + card); }
	public int cardPrice(int card) { return data.get(F_PRICE + card); }
	public int cardQty(int card) { return data.get(F_QTY + card); }
	public int pickDish() { return data.get(F_PICK); }
	public int pickPrice() { return data.get(F_PICK_PRICE); }
	public int tab() { return data.get(F_TAB); }
	public int page() { return data.get(F_PAGE); }
	public int pages() { return data.get(F_PAGES); }
	public int plates() { return data.get(F_PLATES); }
	public int total() { return data.get(F_TOTAL); }
	public int table() { return data.get(F_TABLE); }
	public boolean linked() { return data.get(F_LINKED) != 0; }
	public int activeOrders() { return data.get(F_ACTIVE); }
	/** 0 = no order in this slot, else TableScreenBlockEntity status (WAITING, COOKING, READY). */
	public int orderStatus(int i) { return data.get(F_ORDERS + i * 3); }
	public int orderPlates(int i) { return data.get(F_ORDERS + i * 3 + 1); }
	public int orderAge(int i) { return data.get(F_ORDERS + i * 3 + 2); }
	public ItemStack cardStack(int card) { return slots.get(card).getStack(); }
	public ItemStack pickStack() { return slots.get(PICK_SLOT).getStack(); }
	public ItemStack currencyStack() { return slots.get(CURRENCY_SLOT).getStack(); }

	@Nullable
	private RestaurantServerBlockEntity server() { return be == null ? null : be.server(); }

	private List<Integer> visible(RestaurantServerBlockEntity server, int pick) {
		List<Integer> list = new ArrayList<>();
		for (int i = 0; i < MENU; i++) {
			boolean show = switch (tab) {
				case 0, 1 -> server.available(i);
				case BASKET_TAB -> cart[i] > 0;
				default -> server.available(i) && server.category(i) == tab - 2;
			};
			if (show) list.add(i);
		}
		if (tab == 0 && pick >= 0 && list.remove(Integer.valueOf(pick))) list.add(0, pick);
		if (tab == 1) list.sort(Comparator.comparingInt(server::price));
		return list;
	}

	private void refresh() {
		RestaurantServerBlockEntity server = server();
		data.set(F_LINKED, server == null ? 0 : 1);
		if (be == null) return;
		for (int i = 0; i < MENU; i++) if (server == null || !server.available(i)) cart[i] = 0;

		int pick = server == null ? -1 : server.todaysPick();
		List<Integer> list = server == null ? new ArrayList<>() : visible(server, pick);
		int pages = Math.max(1, (list.size() + CARDS - 1) / CARDS);
		page = Math.max(0, Math.min(pages - 1, page));
		data.set(F_TAB, tab);
		data.set(F_PAGE, page);
		data.set(F_PAGES, pages);
		for (int c = 0; c < CARDS; c++) {
			int index = page * CARDS + c;
			int dish = index < list.size() ? list.get(index) : -1;
			data.set(F_DISH + c, dish);
			data.set(F_PRICE + c, dish < 0 ? 0 : server.price(dish));
			data.set(F_QTY + c, dish < 0 ? 0 : cart[dish]);
			display.setStack(c, dish < 0 ? ItemStack.EMPTY : server.dish(dish).copy());
		}
		data.set(F_PICK, pick);
		data.set(F_PICK_PRICE, pick < 0 ? 0 : server.price(pick));
		display.setStack(PICK_SLOT, pick < 0 ? ItemStack.EMPTY : server.dish(pick).copy());
		display.setStack(CURRENCY_SLOT, server == null ? ItemStack.EMPTY : server.getCurrency().copy());

		int plates = 0, total = 0;
		for (int i = 0; i < MENU; i++) {
			plates += cart[i];
			if (server != null) total += cart[i] * server.price(i);
		}
		data.set(F_PLATES, plates);
		data.set(F_TOTAL, Math.min(total, 32000));
		data.set(F_TABLE, be.getNumber());
		data.set(F_ACTIVE, server == null ? 0 : server.activeOrders(be.getNumber()));
		int slot = 0;
		if (server != null) {
			for (KitchenOrder o : server.orders()) {
				if (o.table != be.getNumber() || slot >= ORDERS) continue;
				int n = 0;
				for (int q : o.qty) n += q;
				data.set(F_ORDERS + slot * 3, o.status + 1);
				data.set(F_ORDERS + slot * 3 + 1, n);
				data.set(F_ORDERS + slot * 3 + 2, Math.min(server.ageSeconds(o), 32000));
				slot++;
			}
		}
		for (; slot < ORDERS; slot++) {
			data.set(F_ORDERS + slot * 3, 0);
			data.set(F_ORDERS + slot * 3 + 1, 0);
			data.set(F_ORDERS + slot * 3 + 2, 0);
		}
	}

	private int lines() {
		int n = 0;
		for (int q : cart) if (q > 0) n++;
		return n;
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

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		RestaurantServerBlockEntity server = server();
		if (be == null || server == null) return false;
		if (id == PREV) {
			page--;
		} else if (id == NEXT) {
			page++;
		} else if (id >= TAB && id < TAB + TABS) {
			tab = id - TAB;
			page = 0;
		} else if (id == CLEAR) {
			java.util.Arrays.fill(cart, 0);
		} else if (id == STAFF) {
			say(player, server.callStaff(be.getNumber()) ? "message.cc_furniture.staff_called" : "message.cc_furniture.staff_wait");
		} else if (id == CHECKOUT) {
			var result = server.placeOrder(player, be.getPos(), cart);
			String key = switch (result) {
				case OK -> "ordered";
				case EMPTY -> "empty";
				case UNAVAILABLE -> "unavailable";
				case TABLE_BUSY -> "busy";
				case NOT_ENOUGH -> "not_enough";
				case NOT_LINKED -> "not_linked";
			};
			say(player, "message.cc_furniture.order_" + key, server.getCurrency().getName(),
				RestaurantServerBlockEntity.MAX_ACTIVE_PER_TABLE, RestaurantServerBlockEntity.MAX_LINES);
			if (result == RestaurantServerBlockEntity.PlaceResult.OK) java.util.Arrays.fill(cart, 0);
		} else if (id >= ADD && id < ADD + MENU) {
			int i = id - ADD;
			if (!server.available(i)) return false;
			if (cart[i] >= RestaurantServerBlockEntity.MAX_QTY || (cart[i] == 0 && lines() >= RestaurantServerBlockEntity.MAX_LINES)) {
				say(player, "message.cc_furniture.order_limit", RestaurantServerBlockEntity.MAX_QTY, RestaurantServerBlockEntity.MAX_LINES);
				return false;
			}
			cart[i]++;
		} else if (id >= REMOVE && id < REMOVE + MENU) {
			int i = id - REMOVE;
			if (cart[i] > 0) cart[i]--;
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
			be.getPos().getX() + 0.5, be.getPos().getY() + 0.5, be.getPos().getZ() + 0.5) <= 64.0);
	}
}
