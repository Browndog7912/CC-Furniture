package com.ccfurniture.restaurant;

import net.minecraft.nbt.NbtCompound;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** One order (table 0 = takeaway, picked up at the counter): how many of each menu entry, and how far along the kitchen is. */
public final class KitchenOrder {
	public static final int WAITING = 0;
	public static final int COOKING = 1;
	public static final int READY = 2;
	/** Only used to mark an order served (the order is then removed). */
	public static final int SERVED = 3;

	public final int id;
	public final int table;
	public final long placedAt;
	public final int[] qty;
	public int status;
	/** Who ordered at a self-service tablet; null for table and POS orders. */
	@Nullable
	public UUID buyer;

	public KitchenOrder(int id, int table, long placedAt, int[] qty) {
		this.id = id;
		this.table = table;
		this.placedAt = placedAt;
		this.qty = qty;
	}

	public int lines() {
		int n = 0;
		for (int q : qty) if (q > 0) n++;
		return n;
	}

	public NbtCompound toNbt() {
		NbtCompound nbt = new NbtCompound();
		nbt.putInt("Id", id);
		nbt.putInt("Table", table);
		nbt.putLong("At", placedAt);
		nbt.putInt("Status", status);
		nbt.putIntArray("Qty", qty);
		if (buyer != null) nbt.putUuid("Buyer", buyer);
		return nbt;
	}

	public static KitchenOrder fromNbt(NbtCompound nbt, int menuSize) {
		int[] stored = nbt.getIntArray("Qty");
		int[] qty = new int[menuSize];
		System.arraycopy(stored, 0, qty, 0, Math.min(stored.length, menuSize));
		KitchenOrder order = new KitchenOrder(nbt.getInt("Id"), nbt.getInt("Table"), nbt.getLong("At"), qty);
		order.status = Math.max(WAITING, Math.min(READY, nbt.getInt("Status")));
		if (nbt.containsUuid("Buyer")) order.buyer = nbt.getUuid("Buyer");
		return order;
	}
}
