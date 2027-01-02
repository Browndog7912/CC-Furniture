package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Who owns a locked smart door and which key and keycards open it (kept in its lower half; server only). */
public class LockedDoorBlockEntity extends ModBlockEntity {
	@Nullable
	public UUID owner;
	@Nullable
	public UUID lock;
	public final Set<UUID> cards = new HashSet<>();
	/** When a door opened by keycard locks itself again (world time), or 0. */
	public long relockAt;

	public LockedDoorBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.LOCKED_DOOR, pos, state);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (owner != null) nbt.putUuid("Owner", owner);
		if (lock != null) nbt.putUuid("Lock", lock);
		NbtList list = new NbtList();
		for (UUID card : cards) {
			NbtCompound c = new NbtCompound();
			c.putUuid("Id", card);
			list.add(c);
		}
		nbt.put("Cards", list);
		nbt.putLong("RelockAt", relockAt);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
		lock = nbt.containsUuid("Lock") ? nbt.getUuid("Lock") : null;
		cards.clear();
		for (NbtElement e : nbt.getList("Cards", NbtElement.COMPOUND_TYPE)) cards.add(((NbtCompound) e).getUuid("Id"));
		relockAt = nbt.getLong("RelockAt");
	}
}
