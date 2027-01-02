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
import java.util.Map;
import java.util.UUID;

/**
 * The ordering screen of a table screen, a self-service tablet or a POS terminal (see the MODE constants). The server works out what is on screen (the tab, the page, six cards) and the client just
 * draws it. The basket lives in this handler only.
 *
 * Tabs: 0 recommended (today's pick first), 1 by price, 2-5 a category (entree, drinks, sides, dessert), 6 the basket.
 * Button ids: PREV, NEXT, CHECKOUT, CLEAR, STAFF, TARGET_PREV, TARGET_NEXT, TAB + tab, ADD + dish, REMOVE + dish.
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
	/** POS and self-service tablet: choose which table (or pickup) the order is for. */
	public static final int TARGET_PREV = 6;
	public static final int TARGET_NEXT = 7;
	public static final int MODE_TABLE = 0, MODE_KIOSK = 1, MODE_POS = 2;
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
	private static final int F_MODE = F_PICK + 10;
	private static final int F_ORDERS = F_PICK + 11; // ORDERS x (status + 1, plates, age, ticket number, table)
	private static final int ORDER_FIELDS = 5;
	private static final int SIZE = F_ORDERS + ORDERS * ORDER_FIELDS;

	private final SimpleInventory display = new SimpleInventory(CARDS + 2);
	private final PropertyDelegate data = new ArrayPropertyDelegate(SIZE);
	private final int[] cart = new int[MENU];
	@Nullable
	private final TableScreenBlockEntity be;
	private int tab;
	private int page;
	private final int mode;
	/** The tab of the Entree category, where the self-service tablet starts. */
	public static final int ENTREE_TAB = 2;
	private final UUID viewer;
	/** POS and self-service tablet: the table the order is for, 0 = pickup. */
	private int target;

	/** Client side. */
	public TableOrderScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, inventory, (TableScreenBlockEntity) null);
		data.set(F_MODE, buf.readByte());
	}

	public TableOrderScreenHandler(int syncId, PlayerInventory inventory, @Nullable TableScreenBlockEntity be) {
		super(ModScreenHandlers.TABLE_ORDER, syncId);
		this.be = be;
		this.viewer = inventory.player.getUuid();
		this.mode = be == null ? MODE_TABLE : be.screenMode();
		if (mode == MODE_KIOSK) tab = ENTREE_TAB;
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
	/** The table number (for a POS or self-service tablet, the chosen one); 0 = takeaway. */
	public int table() { return data.get(F_TABLE); }
	public int mode() { return data.get(F_MODE); }
	public boolean linked() { return data.get(F_LINKED) != 0; }
	public int activeOrders() { return data.get(F_ACTIVE); }
	/** 0 = no order in this slot, else TableScreenBlockEntity status (WAITING, COOKING, READY). */
	public int orderStatus(int i) { return data.get(F_ORDERS + i * ORDER_FIELDS); }
	public int orderPlates(int i) { return data.get(F_ORDERS + i * ORDER_FIELDS + 1); }
	public int orderAge(int i) { return data.get(F_ORDERS + i * ORDER_FIELDS + 2); }
	public int orderId(int i) { return data.get(F_ORDERS + i * ORDER_FIELDS + 3); }
	public int orderTable(int i) { return data.get(F_ORDERS + i * ORDER_FIELDS + 4); }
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

	/** The table number orders from this screen go to. */
	private int number() { return mode == MODE_TABLE ? be.getNumber() : target; }

	/** Steps through pickup (0) and the table numbers. */
	private void stepTarget(RestaurantServerBlockEntity server, int direction) {
		List<Integer> choices = new ArrayList<>();
		choices.add(0);
		server.tableList().stream().map(Map.Entry::getValue).sorted().forEach(choices::add);
		int index = Math.max(0, choices.indexOf(target));
		target = choices.get(Math.floorMod(index + direction, choices.size()));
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
		if (target != 0 && (server == null || server.tableList().stream().noneMatch(e -> e.getValue() == target))) target = 0;
		int number = number();
		data.set(F_MODE, mode);
		data.set(F_TABLE, number);
		data.set(F_ACTIVE, server == null ? 0 : server.activeOrders(number));
		int slot = 0;
		if (server != null) {
			for (KitchenOrder o : server.orders()) {
				// a self-service tablet shows the viewer's own orders, whichever table they are for
				boolean mine = mode == MODE_KIOSK ? viewer.equals(o.buyer) : o.table == number;
				if (!mine || slot >= ORDERS) continue;
				int n = 0;
				for (int q : o.qty) n += q;
				data.set(F_ORDERS + slot * ORDER_FIELDS, o.status + 1);
				data.set(F_ORDERS + slot * ORDER_FIELDS + 1, n);
				data.set(F_ORDERS + slot * ORDER_FIELDS + 2, Math.min(server.ageSeconds(o), 32000));
				data.set(F_ORDERS + slot * ORDER_FIELDS + 3, o.id);
				data.set(F_ORDERS + slot * ORDER_FIELDS + 4, o.table);
				slot++;
			}
		}
		for (; slot < ORDERS; slot++) {
			for (int f = 0; f < ORDER_FIELDS; f++) data.set(F_ORDERS + slot * ORDER_FIELDS + f, 0);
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
			say(player, server.callStaff(number()) ? "message.cc_furniture.staff_called" : "message.cc_furniture.staff_wait");
		} else if ((id == TARGET_PREV || id == TARGET_NEXT) && mode != MODE_TABLE) {
			stepTarget(server, id == TARGET_NEXT ? 1 : -1);
		} else if (id == CHECKOUT) {
			if (be.server() == null) return false;
			int number = number();
			var result = server.placeOrder(player, number, mode == MODE_KIOSK ? player.getUuid() : null, cart);
			String key = switch (result) {
				case OK -> "ordered";
				case EMPTY -> "empty";
				case UNAVAILABLE -> "unavailable";
				case TABLE_BUSY -> number == 0 ? "busy_takeaway" : "busy";
				case NOT_ENOUGH -> "not_enough";
				case NOT_LINKED -> "not_linked";
				case TOO_MANY -> "too_many";
			};
			if (result == RestaurantServerBlockEntity.PlaceResult.OK && number == 0) {
				say(player, "message.cc_furniture.order_takeaway", server.lastOrderId());
			} else if (result == RestaurantServerBlockEntity.PlaceResult.TOO_MANY) {
				say(player, "message.cc_furniture.order_max_items", server.maxItems());
			} else {
				say(player, "message.cc_furniture.order_" + key, server.getCurrency().getName(),
					RestaurantServerBlockEntity.MAX_ACTIVE_PER_TABLE, RestaurantServerBlockEntity.MAX_LINES);
			}
			if (result == RestaurantServerBlockEntity.PlaceResult.OK) {
				java.util.Arrays.fill(cart, 0);
				// the next customer at a self-service tablet starts on pickup again
				if (mode == MODE_KIOSK) target = 0;
			}
		} else if (id >= ADD && id < ADD + MENU) {
			int i = id - ADD;
			if (!server.available(i)) return false;
			if (cart[i] >= RestaurantServerBlockEntity.MAX_QTY || (cart[i] == 0 && lines() >= RestaurantServerBlockEntity.MAX_LINES)) {
				say(player, "message.cc_furniture.order_limit", RestaurantServerBlockEntity.MAX_QTY, RestaurantServerBlockEntity.MAX_LINES);
				return false;
			}
			if (java.util.Arrays.stream(cart).sum() >= server.maxItems()) {
				say(player, "message.cc_furniture.order_max_items", server.maxItems());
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
