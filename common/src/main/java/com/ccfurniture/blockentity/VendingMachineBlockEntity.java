package com.ccfurniture.blockentity;

import com.ccfurniture.util.Compat;
import com.ccfurniture.platform.Platform;
import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.screen.VendingOwnerScreenHandler;
import com.ccfurniture.screen.VendingShopScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Stock is a 9 x 3 grid: each column is one product (up to 3 stacks of it) with its own price.
 * A purchase gives one item. Payments collect in the earnings slots.
 *
 * This deliberately does not implement Inventory, so hoppers and pipes can't take stock or money.
 */
public class VendingMachineBlockEntity extends ModBlockEntity {
	public static final int PRODUCTS = 9;
	public static final int ROWS = 3;
	public static final int STOCK_SIZE = PRODUCTS * ROWS;
	public static final int EARNINGS_SIZE = 9;
	public static final int MAX_PRICE = 999;

	private final SimpleInventory stock = new SimpleInventory(STOCK_SIZE);
	/** One item per column saying what the currency is. These are templates, not real items. */
	private final SimpleInventory prices = new SimpleInventory(PRODUCTS);
	private final SimpleInventory earnings = new SimpleInventory(EARNINGS_SIZE);
	private final int[] amounts = new int[PRODUCTS];
	/** What each column last held, so a price never carries over to a different product. */
	private final DefaultedList<ItemStack> lastProducts = DefaultedList.ofSize(PRODUCTS, ItemStack.EMPTY);
	@Nullable
	private UUID owner;
	private boolean loading;

	public VendingMachineBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.VENDING_MACHINE, pos, state);
		stock.addListener(inv -> onStockChanged());
		prices.addListener(inv -> markDirty());
		earnings.addListener(inv -> markDirty());
	}

	// ---- ownership ----

	public void setOwner(UUID uuid) {
		owner = uuid;
		markDirty();
		if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	public boolean isOwner(PlayerEntity player) { return owner != null && owner.equals(player.getUuid()); }

	/** The owner, or an operator in creative (to clean up abandoned machines). */
	public boolean canBreak(PlayerEntity player) {
		return owner == null || isOwner(player) || player.isCreativeLevelTwoOp();
	}

	public boolean isInReach(PlayerEntity player) {
		return !isRemoved() && world != null && world.getBlockEntity(pos) == this
			&& player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5) <= 64.0;
	}

	// ---- stock and prices ----

	public Inventory getStock() { return stock; }

	public Inventory getPrices() { return prices; }

	public Inventory getEarnings() { return earnings; }

	/** A column holds only one kind of item. */
	public static boolean columnAccepts(Inventory inv, int slot, ItemStack stack) {
		for (int row = 0; row < ROWS; row++) {
			int other = row * PRODUCTS + slot % PRODUCTS;
			ItemStack there = inv.getStack(other);
			if (other != slot && !there.isEmpty() && !Compat.canCombine(there, stack)) return false;
		}
		return true;
	}

	/** One of the product in this column, or empty if sold out. */
	public ItemStack getProduct(int column) {
		for (int row = 0; row < ROWS; row++) {
			ItemStack s = stock.getStack(row * PRODUCTS + column);
			if (!s.isEmpty()) return s.copyWithCount(1);
		}
		return ItemStack.EMPTY;
	}

	public int getStockCount(int column) {
		int total = 0;
		for (int row = 0; row < ROWS; row++) total += stock.getStack(row * PRODUCTS + column).getCount();
		return total;
	}

	public ItemStack getCurrency(int column) { return prices.getStack(column); }

	/** The price amount, or 0 if the column is not for sale. */
	public int getAmount(int column) { return prices.getStack(column).isEmpty() ? 0 : amounts[column]; }

	public void setCurrency(int column, ItemStack currency) {
		amounts[column] = Math.max(1, amounts[column]);
		prices.setStack(column, currency.copyWithCount(1));
	}

	public void changeAmount(int column, int delta) {
		if (prices.getStack(column).isEmpty()) return;
		amounts[column] = Math.max(1, Math.min(MAX_PRICE, amounts[column] + delta));
		markDirty();
	}

	public void clearPrice(int column) {
		amounts[column] = 0;
		prices.setStack(column, ItemStack.EMPTY);
	}

	private void onStockChanged() {
		if (loading) return;
		for (int column = 0; column < PRODUCTS; column++) {
			ItemStack now = getProduct(column);
			if (now.isEmpty()) continue;
			ItemStack before = lastProducts.get(column);
			if (!before.isEmpty() && !Compat.canCombine(before, now)) clearPrice(column);
			lastProducts.set(column, now);
		}
		markDirty();
	}

	// ---- buying ----

	/** Sells one item from the column. Runs on the server; every check happens before anything moves. */
	public void purchase(ServerPlayerEntity player, int column) {
		if (column < 0 || column >= PRODUCTS) return;
		ItemStack product = getProduct(column);
		int amount = getAmount(column);
		if (product.isEmpty()) { fail(player, "message.cc_furniture.vending_sold_out"); return; }
		if (amount <= 0) { fail(player, "message.cc_furniture.vending_no_price"); return; }
		ItemStack currency = getCurrency(column).copy();

		int held = 0;
		for (ItemStack s : player.getInventory().main) {
			if (Compat.canCombine(s, currency)) held += s.getCount();
		}
		if (held < amount) { fail(player, "message.cc_furniture.vending_cannot_afford"); return; }

		int room = 0;
		for (int i = 0; i < EARNINGS_SIZE; i++) {
			ItemStack s = earnings.getStack(i);
			if (s.isEmpty()) room += currency.getMaxCount();
			else if (Compat.canCombine(s, currency)) room += s.getMaxCount() - s.getCount();
		}
		if (room < amount) { fail(player, "message.cc_furniture.vending_full"); return; }

		int owed = amount;
		for (ItemStack s : player.getInventory().main) {
			if (owed > 0 && Compat.canCombine(s, currency)) {
				int take = Math.min(owed, s.getCount());
				s.decrement(take);
				owed -= take;
			}
		}
		addEarnings(currency, amount);
		removeOne(column);
		player.getInventory().offerOrDrop(product);
		world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.8f, 0.7f);
	}

	private void addEarnings(ItemStack currency, int amount) {
		for (int i = 0; i < EARNINGS_SIZE && amount > 0; i++) {
			ItemStack s = earnings.getStack(i);
			if (!s.isEmpty() && Compat.canCombine(s, currency)) {
				int move = Math.max(0, Math.min(amount, s.getMaxCount() - s.getCount()));
				s.increment(move);
				amount -= move;
			}
		}
		for (int i = 0; i < EARNINGS_SIZE && amount > 0; i++) {
			if (earnings.getStack(i).isEmpty()) {
				int move = Math.min(amount, currency.getMaxCount());
				earnings.setStack(i, currency.copyWithCount(move));
				amount -= move;
			}
		}
		earnings.markDirty();
	}

	private void removeOne(int column) {
		for (int row = ROWS - 1; row >= 0; row--) {
			ItemStack s = stock.getStack(row * PRODUCTS + column);
			if (!s.isEmpty()) {
				s.decrement(1);
				stock.markDirty();
				return;
			}
		}
	}

	private void fail(ServerPlayerEntity player, String key) {
		player.sendMessage(Text.translatable(key), true);
		world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.6f, 0.8f);
	}

	// ---- GUIs ----

	public void openShop(ServerPlayerEntity player) { open(player, false); }

	public void openOwnerScreen(ServerPlayerEntity player) {
		if (!isOwner(player)) {
			player.sendMessage(Text.translatable("message.cc_furniture.vending_not_owner"), true);
			return;
		}
		open(player, true);
	}

	private void open(ServerPlayerEntity player, boolean manage) {
		Platform.openMenu(player, new ModMenuFactory() {
			@Override
			public Text getDisplayName() {
				return Text.translatable(manage ? "container.cc_furniture.vending_machine_owner"
					: "container.cc_furniture.vending_machine");
			}

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return manage ? new VendingOwnerScreenHandler(syncId, inventory, VendingMachineBlockEntity.this)
					: new VendingShopScreenHandler(syncId, inventory, VendingMachineBlockEntity.this);
			}

			@Override
			public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {}
		});
	}

	// ---- removal, saving, syncing ----

	public void dropContents() {
		ItemScatterer.spawn(world, pos, stock);
		ItemScatterer.spawn(world, pos, earnings);
	}

	private void write(NbtCompound nbt, String key, Inventory inv) {
		DefaultedList<ItemStack> list = DefaultedList.ofSize(inv.size(), ItemStack.EMPTY);
		for (int i = 0; i < inv.size(); i++) list.set(i, inv.getStack(i));
		nbt.put(key, writeItems(new NbtCompound(), list));
	}

	private void read(NbtCompound nbt, String key, Inventory inv) {
		DefaultedList<ItemStack> list = DefaultedList.ofSize(inv.size(), ItemStack.EMPTY);
		readItems(nbt.getCompound(key), list);
		for (int i = 0; i < inv.size(); i++) inv.setStack(i, list.get(i));
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (owner != null) nbt.putUuid("Owner", owner);
		write(nbt, "Stock", stock);
		write(nbt, "Prices", prices);
		write(nbt, "Earnings", earnings);
		NbtCompound last = new NbtCompound();
		nbt.put("LastProducts", writeItems(last, lastProducts));
		nbt.putIntArray("Amounts", amounts);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		loading = true;
		owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
		read(nbt, "Stock", stock);
		read(nbt, "Prices", prices);
		read(nbt, "Earnings", earnings);
		lastProducts.clear();
		readItems(nbt.getCompound("LastProducts"), lastProducts);
		int[] saved = nbt.getIntArray("Amounts");
		for (int i = 0; i < PRODUCTS; i++) amounts[i] = i < saved.length ? saved[i] : 0;
		loading = false;
	}

	/** Clients only need the owner (for the breaking check), not the contents. */
	@Override
	protected NbtCompound initialData() {
		NbtCompound nbt = new NbtCompound();
		if (owner != null) nbt.putUuid("Owner", owner);
		return nbt;
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}
}
