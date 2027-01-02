package com.ccfurniture.blockentity;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.restaurant.KitchenOrder;
import com.ccfurniture.screen.RestaurantServerScreenHandler;
import com.ccfurniture.screen.KitchenOrdersScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The kitchen's order screen. The owner sets the menu (a dish item and a price for up to 12 entries, paid in one
 * currency item) and links table screens to it. Placed orders show up as tickets that anyone can move along:
 * waiting, cooking, ready, served.
 */
public class RestaurantServerBlockEntity extends ModBlockEntity {
	public static final int MENU = 96;
	public static final int CATEGORIES = 4;
	public static final int MAX_QTY = 9;
	public static final int MAX_LINES = 6;
	public static final int MAX_PRICE = 999;
	/** The highest "max items per order" a server can be set to (also the default): every line full. */
	public static final int ITEM_LIMIT = MAX_QTY * MAX_LINES;
	public static final int MAX_ACTIVE_PER_TABLE = 3;
	/** Most open takeaway orders per restaurant. */
	public static final int MAX_TAKEAWAY = 24;
	private static final int FIRST_ORDER_ID = 1000;
	private static final int LAST_ORDER_ID = 30000;

	public enum PlaceResult { OK, EMPTY, UNAVAILABLE, TABLE_BUSY, NOT_ENOUGH, NOT_LINKED, TOO_MANY }

	@Nullable
	private UUID owner;
	private final ItemStack[] dishes = new ItemStack[MENU];
	private final int[] prices = new int[MENU];
	private final int[] categories = new int[MENU];
	/** The random "today's pick" (a menu index, or -1) and the in-game day it was picked on. */
	private int pick = -1;
	private long pickDay = -1;
	private final List<BlockPos> kitchens = new ArrayList<>();
	/** Self-service tablets and POS terminals. */
	private final List<BlockPos> counters = new ArrayList<>();
	/** Table numbers that asked for staff (0 = the counter). */
	private final List<Integer> calls = new ArrayList<>();
	private final Map<Integer, Long> lastCall = new HashMap<>();
	private ItemStack currency = new ItemStack(Items.EMERALD);
	private int earnings;
	/** Most items in one order, set by the owner. */
	private int maxItems = ITEM_LIMIT;
	private int nextOrderId = FIRST_ORDER_ID;
	private final List<KitchenOrder> orders = new ArrayList<>();
	private final Map<BlockPos, Integer> tables = new LinkedHashMap<>();
	/** waiting, cooking, ready: what the screen shows. Clients get only these (and the owner). */
	private int[] counts = new int[3];

	public RestaurantServerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.RESTAURANT_SERVER, pos, state);
		Arrays.fill(dishes, ItemStack.EMPTY);
	}

	// ---- ownership ----
	public void setOwner(UUID uuid) {
		owner = uuid;
		markDirty();
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	public boolean isOwner(PlayerEntity player) { return owner != null && owner.equals(player.getUuid()); }

	/** Who may open and change the settings: the owner, or an operator in creative. */
	public boolean canManage(PlayerEntity player) { return isOwner(player) || player.isCreativeLevelTwoOp(); }

	/** The owner, or an operator in creative (to clean up abandoned kitchens). */
	public boolean canBreak(PlayerEntity player) {
		return owner == null || isOwner(player) || player.isCreativeLevelTwoOp();
	}

	public boolean isInReach(PlayerEntity player) {
		return player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
	}

	// ---- menu ----
	public ItemStack dish(int i) { return dishes[i]; }
	public int price(int i) { return prices[i]; }
	public boolean available(int i) { return i >= 0 && i < MENU && !dishes[i].isEmpty() && prices[i] > 0; }
	public ItemStack getCurrency() { return currency; }
	public int getEarnings() { return earnings; }

	public void setDish(int i, ItemStack stack) {
		dishes[i] = stack.copyWithCount(1);
		if (prices[i] <= 0) prices[i] = 1;
		changed();
	}

	public void changePrice(int i, int delta) {
		if (dishes[i].isEmpty()) return;
		prices[i] = Math.max(0, Math.min(MAX_PRICE, prices[i] + delta));
		changed();
	}

	public void clearEntry(int i) {
		dishes[i] = ItemStack.EMPTY;
		prices[i] = 0;
		categories[i] = 0;
		if (pick == i) pick = -1;
		changed();
	}

	public int category(int i) { return categories[i]; }

	public void cycleCategory(int i) {
		if (dishes[i].isEmpty()) return;
		categories[i] = (categories[i] + 1) % CATEGORIES;
		changed();
	}

	/** Today's pick: a random dish from the menu, chosen again every in-game day. -1 if the menu is empty. */
	public int todaysPick() {
		if (world == null || world.isClient) return pick;
		long day = world.getTimeOfDay() / 24000L;
		if (day != pickDay || (!available(pick) && hasDishes())) rerollPick(day);
		return pick;
	}

	private boolean hasDishes() {
		for (int i = 0; i < MENU; i++) if (available(i)) return true;
		return false;
	}

	public void rerollPick() {
		if (world != null) rerollPick(world.getTimeOfDay() / 24000L);
	}

	private void rerollPick(long day) {
		List<Integer> choices = new ArrayList<>();
		for (int i = 0; i < MENU; i++) if (available(i)) choices.add(i);
		int old = pick;
		if (choices.isEmpty()) pick = -1;
		else if (choices.size() == 1) pick = choices.get(0);
		else {
			choices.remove(Integer.valueOf(old));
			pick = choices.get(world.random.nextInt(choices.size()));
		}
		pickDay = day;
		markDirty();
	}

	public int maxItems() { return maxItems; }

	public void changeMaxItems(int delta) {
		maxItems = Math.max(1, Math.min(ITEM_LIMIT, maxItems + delta));
		changed();
	}

	public void setCurrency(ItemStack stack) {
		currency = stack.copyWithCount(1);
		changed();
	}

	public void collectEarnings(PlayerEntity player) {
		while (earnings > 0) {
			int n = Math.min(earnings, currency.getMaxCount());
			player.getInventory().offerOrDrop(new ItemStack(currency.getItem(), n));
			earnings -= n;
		}
		changed();
	}

	/** Drops the uncollected earnings when the screen is broken. */
	public List<ItemStack> earningsStacks() {
		List<ItemStack> out = new ArrayList<>();
		int left = earnings;
		while (left > 0) {
			int n = Math.min(left, currency.getMaxCount());
			out.add(new ItemStack(currency.getItem(), n));
			left -= n;
		}
		return out;
	}

	// ---- tables ----
	public int tableNumber(BlockPos table) { return tables.getOrDefault(table, 0); }

	public List<Map.Entry<BlockPos, Integer>> tableList() { return new ArrayList<>(tables.entrySet()); }

	/** Adds a table (or finds its number). @return the table number, or 0 if the restaurant has the most tables. */
	public int registerTable(BlockPos table) {
		if (world == null) return 0;
		tables.entrySet().removeIf(e -> !e.getKey().equals(table) && world.isChunkLoaded(e.getKey())
			&& !(world.getBlockEntity(e.getKey()) instanceof TableScreenBlockEntity t && t.isLinkedTo(pos)));
		Integer existing = tables.get(table);
		if (existing != null) return existing;
		for (int n = 1; n <= CCFurnitureConfig.restaurantMaxTables; n++) {
			if (!tables.containsValue(n)) {
				tables.put(table.toImmutable(), n);
				markDirty();
				return n;
			}
		}
		return 0;
	}

	/** Forgets a table screen, ordering tablet or POS terminal. */
	public void unregisterTable(BlockPos table) {
		boolean counter = counters.remove(table);
		if (tables.remove(table) != null || counter) markDirty();
	}

	// ---- counters: ordering tablets and POS terminals ----
	public boolean hasCounter(BlockPos counter) { return counters.contains(counter); }

	/** @return false if the restaurant already has the most counters (the same limit as for tables) */
	public boolean registerCounter(BlockPos counter) {
		if (world == null) return false;
		counters.removeIf(c -> !c.equals(counter) && world.isChunkLoaded(c)
			&& !(world.getBlockEntity(c) instanceof CounterScreenBlockEntity be && be.isLinkedTo(pos)));
		if (counters.contains(counter)) return true;
		if (counters.size() >= CCFurnitureConfig.restaurantMaxTables) return false;
		counters.add(counter.toImmutable());
		markDirty();
		return true;
	}

	@Nullable
	private BlockPos tablePos(int number) {
		for (Map.Entry<BlockPos, Integer> e : tables.entrySet()) if (e.getValue() == number) return e.getKey();
		return null;
	}

	// ---- kitchen screens ----
	public boolean hasKitchen(BlockPos kitchen) { return kitchens.contains(kitchen); }


	/** @return false if the restaurant already has the most kitchen screens */
	public boolean registerKitchen(BlockPos kitchen) {
		if (world == null) return false;
		kitchens.removeIf(k -> !k.equals(kitchen) && world.isChunkLoaded(k)
			&& !(world.getBlockEntity(k) instanceof KitchenScreenBlockEntity ks && ks.isLinkedTo(pos)));
		if (kitchens.contains(kitchen)) return true;
		if (kitchens.size() >= CCFurnitureConfig.kitchenMaxScreens) return false;
		kitchens.add(kitchen.toImmutable());
		markDirty();
		return true;
	}

	public void unregisterKitchen(BlockPos kitchen) {
		if (kitchens.remove(kitchen)) markDirty();
	}

	/** Sends the order counts and staff calls to the kitchen screens' displays. */
	public void pushToKitchens() {
		if (world == null || world.isClient) return;
		for (BlockPos k : kitchens) {
			if (world.isChunkLoaded(k) && world.getBlockEntity(k) instanceof KitchenScreenBlockEntity ks && ks.isLinkedTo(pos)) {
				ks.sync(counts, calls.size());
			}
		}
	}

	// ---- staff calls ----
	public List<Integer> calls() { return calls; }

	/** A table asks for a member of staff. @return false while that table is still on cooldown */
	public boolean callStaff(int table) {
		if (world == null) return false;
		long now = world.getTime();
		Long last = lastCall.get(table);
		if (last != null && now - last < 200) return false;
		lastCall.put(table, now);
		if (!calls.contains(table) && calls.size() < 8) calls.add(table);
		for (BlockPos k : kitchens) {
			if (world.isChunkLoaded(k)) {
				world.playSound(null, k, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 1.0f, 1.0f);
			}
		}
		changed();
		return true;
	}

	public void clearCalls() {
		if (calls.isEmpty()) return;
		calls.clear();
		changed();
	}

	// ---- orders ----
	public List<KitchenOrder> orders() { return orders; }

	public int activeOrders(int table) {
		int n = 0;
		for (KitchenOrder o : orders) if (o.table == table) n++;
		return n;
	}

	public int statusFor(int table) {
		int best = TableScreenBlockEntity.NONE;
		for (KitchenOrder o : orders) {
			if (o.table == table) best = Math.max(best, o.status + 1);
		}
		return best;
	}

	public int totalFor(int[] cart) {
		int total = 0;
		for (int i = 0; i < MENU; i++) total += cart[i] * prices[i];
		return total;
	}

	/** How many open takeaway orders this player placed at an ordering tablet. */
	private int takeawayOrders(UUID buyer) {
		int n = 0;
		for (KitchenOrder o : orders) if (o.table == 0 && buyer.equals(o.buyer)) n++;
		return n;
	}

	/**
	 * Takes the payment from the player and sends the order to the kitchen. The caller checks the screen is linked.
	 * @param number the table, or 0 for takeaway
	 * @param buyer who picks up a self-service order, else null
	 */
	public PlaceResult placeOrder(PlayerEntity player, int number, @Nullable UUID buyer, int[] cart) {
		if (world == null || number != 0 && tablePos(number) == null) return PlaceResult.NOT_LINKED;
		int lines = 0, items = 0;
		for (int i = 0; i < MENU; i++) {
			if (cart[i] <= 0) continue;
			if (!available(i) || cart[i] > MAX_QTY) return PlaceResult.UNAVAILABLE;
			lines++;
			items += cart[i];
		}
		if (items > maxItems) return PlaceResult.TOO_MANY;
		if (lines == 0) return PlaceResult.EMPTY;
		if (lines > MAX_LINES) return PlaceResult.UNAVAILABLE;
		boolean busy = number != 0 ? activeOrders(number) >= MAX_ACTIVE_PER_TABLE
			: activeOrders(0) >= MAX_TAKEAWAY || buyer != null && takeawayOrders(buyer) >= MAX_ACTIVE_PER_TABLE;
		if (busy) return PlaceResult.TABLE_BUSY;
		int total = totalFor(cart);
		if (!take(player, currency.getItem(), total)) return PlaceResult.NOT_ENOUGH;

		earnings += total;
		KitchenOrder order = new KitchenOrder(newOrderId(), number, world.getTime(), Arrays.copyOf(cart, MENU));
		order.buyer = buyer;
		orders.add(order);
		world.playSound(null, pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.BLOCKS, 0.8f, 1.2f);
		changed();
		return PlaceResult.OK;
	}

	public int lastOrderId() { return orders.isEmpty() ? 0 : orders.get(orders.size() - 1).id; }

	private int newOrderId() {
		while (true) {
			int id = nextOrderId++;
			if (nextOrderId > LAST_ORDER_ID) nextOrderId = FIRST_ORDER_ID;
			boolean used = false;
			for (KitchenOrder o : orders) if (o.id == id) used = true;
			if (!used) return id;
		}
	}

	/** Moves an order one step on (waiting, cooking, ready, served). */
	public boolean advance(int id) {
		for (KitchenOrder o : orders) if (o.id == id) return moveTo(o, o.status + 1);
		return false;
	}

	/** @param status a KitchenOrder status; SERVED removes the order. Only moves forwards. */
	public boolean advanceTo(int id, int status) {
		for (KitchenOrder o : orders) if (o.id == id) return moveTo(o, status);
		return false;
	}

	private boolean moveTo(KitchenOrder order, int status) {
		if (status <= order.status) return false;
		if (status >= KitchenOrder.SERVED) {
			orders.remove(order);
		} else {
			order.status = status;
			if (status == KitchenOrder.READY && world != null && order.table == 0) {
				announcePickup(order);
			} else if (status == KitchenOrder.READY && world != null) {
				BlockPos table = tablePos(order.table);
				if (table != null) {
					world.playSound(null, table, SoundEvents.BLOCK_BELL_USE, SoundCategory.BLOCKS, 0.7f, 1.4f);
				}
			}
		}
		changed();
		return true;
	}

	/** A takeaway order is ready: ring the counters and tell whoever ordered it. */
	private void announcePickup(KitchenOrder order) {
		for (BlockPos c : counters) {
			if (world.isChunkLoaded(c)) world.playSound(null, c, SoundEvents.BLOCK_BELL_USE, SoundCategory.BLOCKS, 0.7f, 1.4f);
		}
		if (order.buyer == null || world.getServer() == null) return;
		ServerPlayerEntity buyer = world.getServer().getPlayerManager().getPlayer(order.buyer);
		if (buyer != null) buyer.sendMessage(Text.translatable("message.cc_furniture.order_pickup", order.id), false);
	}

	private void recount() {
		counts = new int[3];
		for (KitchenOrder o : orders) counts[o.status]++;
	}


	private void changed() {
		recount();
		markDirty();
		if (world == null || world.isClient) return;
		for (Map.Entry<BlockPos, Integer> e : tables.entrySet()) {
			if (world.isChunkLoaded(e.getKey()) && world.getBlockEntity(e.getKey()) instanceof TableScreenBlockEntity t && t.isLinkedTo(pos)) {
				t.setStatus(statusFor(e.getValue()));
			}
		}
		pushToKitchens();
		world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	private static boolean take(PlayerEntity player, Item item, int amount) {
		PlayerInventory inv = player.getInventory();
		int have = 0;
		for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(item)) have += inv.getStack(i).getCount();
		if (have < amount) return false;
		int left = amount;
		for (int i = 0; i < inv.size() && left > 0; i++) {
			ItemStack s = inv.getStack(i);
			if (!s.isOf(item)) continue;
			int t = Math.min(left, s.getCount());
			s.decrement(t);
			left -= t;
		}
		inv.markDirty();
		return true;
	}

	public int ageSeconds(KitchenOrder order) {
		return world == null ? 0 : (int) Math.max(0, (world.getTime() - order.placedAt) / 20);
	}

	// ---- GUIs ----
	/** The staff's ticket list. @param anchor the kitchen screen it was opened from (the player must stay near it) */
	public void openOrders(ServerPlayerEntity player, BlockPos anchor) {
		RestaurantServerBlockEntity server = this;
		Platform.openMenu(player, new ModMenuFactory() {
			@Override
			public Text getDisplayName() { return Text.translatable("container.cc_furniture.kitchen_orders"); }

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return new KitchenOrdersScreenHandler(syncId, inventory, server, anchor);
			}

			@Override
			public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {}
		});
	}

	/** The owner's settings: menu, prices, currency, earnings. */
	public void openSettings(ServerPlayerEntity player) {
		RestaurantServerBlockEntity server = this;
		Platform.openMenu(player, new ModMenuFactory() {
			@Override
			public Text getDisplayName() { return Text.translatable("container.cc_furniture.restaurant_server"); }

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return new RestaurantServerScreenHandler(syncId, inventory, server);
			}

			@Override
			public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {}
		});
	}

	// ---- saving and syncing ----
	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (owner != null) nbt.putUuid("Owner", owner);
		NbtList menu = new NbtList();
		for (int i = 0; i < MENU; i++) {
			NbtCompound entry = new NbtCompound();
			if (!dishes[i].isEmpty()) entry.put("Dish", stackToNbt(dishes[i]));
			entry.putInt("Price", prices[i]);
			entry.putInt("Category", categories[i]);
			menu.add(entry);
		}
		nbt.put("Menu", menu);
		nbt.put("Currency", stackToNbt(currency));
		nbt.putInt("Earnings", earnings);
		nbt.putInt("MaxItems", maxItems);
		nbt.putInt("NextId", nextOrderId);
		NbtList orderList = new NbtList();
		for (KitchenOrder o : orders) orderList.add(o.toNbt());
		nbt.put("Orders", orderList);
		NbtList tableList = new NbtList();
		for (Map.Entry<BlockPos, Integer> e : tables.entrySet()) {
			NbtCompound t = new NbtCompound();
			t.putLong("Pos", e.getKey().asLong());
			t.putInt("Number", e.getValue());
			tableList.add(t);
		}
		nbt.put("Tables", tableList);
		nbt.putInt("Pick", pick);
		nbt.putLong("PickDay", pickDay);
		NbtList kitchenList = new NbtList();
		for (BlockPos k : kitchens) kitchenList.add(net.minecraft.nbt.NbtLong.of(k.asLong()));
		nbt.put("Kitchens", kitchenList);
		NbtList counterList = new NbtList();
		for (BlockPos c : counters) counterList.add(net.minecraft.nbt.NbtLong.of(c.asLong()));
		nbt.put("Counters", counterList);
		nbt.putIntArray("Calls", calls.stream().mapToInt(Integer::intValue).toArray());
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
		if (nbt.contains("Menu", NbtElement.LIST_TYPE)) {
			NbtList menu = nbt.getList("Menu", NbtElement.COMPOUND_TYPE);
			for (int i = 0; i < MENU; i++) {
				NbtCompound entry = i < menu.size() ? menu.getCompound(i) : new NbtCompound();
				dishes[i] = entry.contains("Dish") ? stackFromNbt(entry.getCompound("Dish")) : ItemStack.EMPTY;
				prices[i] = Math.max(0, Math.min(MAX_PRICE, entry.getInt("Price")));
				categories[i] = Math.max(0, Math.min(CATEGORIES - 1, entry.getInt("Category")));
			}
		}
		if (nbt.contains("Currency")) {
			ItemStack c = stackFromNbt(nbt.getCompound("Currency"));
			if (!c.isEmpty()) currency = c;
		}
		earnings = nbt.getInt("Earnings");
		maxItems = nbt.contains("MaxItems") ? Math.max(1, Math.min(ITEM_LIMIT, nbt.getInt("MaxItems"))) : ITEM_LIMIT;
		if (nbt.contains("NextId")) nextOrderId = nbt.getInt("NextId");
		if (nbt.contains("Orders", NbtElement.LIST_TYPE)) {
			orders.clear();
			for (NbtElement e : nbt.getList("Orders", NbtElement.COMPOUND_TYPE)) {
				orders.add(KitchenOrder.fromNbt((NbtCompound) e, MENU));
			}
			recount();
		}
		pick = nbt.contains("Pick") ? nbt.getInt("Pick") : -1;
		pickDay = nbt.contains("PickDay") ? nbt.getLong("PickDay") : -1;
		kitchens.clear();
		for (NbtElement e : nbt.getList("Kitchens", NbtElement.LONG_TYPE)) {
			kitchens.add(BlockPos.fromLong(((net.minecraft.nbt.NbtLong) e).longValue()));
		}
		counters.clear();
		for (NbtElement e : nbt.getList("Counters", NbtElement.LONG_TYPE)) {
			counters.add(BlockPos.fromLong(((net.minecraft.nbt.NbtLong) e).longValue()));
		}
		calls.clear();
		for (int n : nbt.getIntArray("Calls")) calls.add(n);
		if (nbt.contains("Tables", NbtElement.LIST_TYPE)) {
			tables.clear();
			for (NbtElement e : nbt.getList("Tables", NbtElement.COMPOUND_TYPE)) {
				NbtCompound t = (NbtCompound) e;
				tables.put(BlockPos.fromLong(t.getLong("Pos")), t.getInt("Number"));
			}
		}
	}

	/** Clients only need the owner (for the breaking check). */
	@Override
	protected NbtCompound initialData() {
		NbtCompound nbt = new NbtCompound();
		if (owner != null) nbt.putUuid("Owner", owner);
		return nbt;
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
