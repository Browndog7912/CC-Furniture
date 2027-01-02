package com.ccfurniture.blockentity;

import com.ccfurniture.util.WaterContainer;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

/** A block entity with one water tank. */
public abstract class WaterBlockEntity extends ModBlockEntity implements WaterContainer {
	private final int capacity;
	protected int water;
	protected boolean purified;

	protected WaterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
		super(type, pos, state);
		this.capacity = capacity;
	}

	@Override
	public int waterMl() { return water; }

	@Override
	public int capacityMl() { return capacity; }

	@Override
	public boolean purified() { return purified; }

	/** Subclasses can refuse some water, for example unpurified water. */
	protected boolean acceptsWater(boolean clean) { return true; }

	/** Called after the amount of water changed. */
	protected void onWaterChanged() {}

	@Override
	public int addWater(int ml, boolean clean) {
		if (ml <= 0 || !acceptsWater(clean)) return 0;
		int accepted = Math.min(capacity - water, ml);
		if (accepted <= 0) return 0;
		purified = water == 0 ? clean : purified && clean;
		water += accepted;
		markDirty();
		onWaterChanged();
		return accepted;
	}

	@Override
	public int takeWater(int ml) {
		int taken = Math.min(ml, water);
		if (taken <= 0) return 0;
		water -= taken;
		if (water == 0) purified = false;
		markDirty();
		onWaterChanged();
		return taken;
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putInt("Water", water);
		nbt.putBoolean("Purified", purified);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		water = Math.max(0, Math.min(capacity, nbt.getInt("Water")));
		purified = nbt.getBoolean("Purified");
	}
}
