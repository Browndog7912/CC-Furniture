package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

/** Drinking fountain: remembers whether a computer shut it off and how much water was used. */
public class DrinkingFountainBlockEntity extends ModBlockEntity {
	private boolean enabled = true;
	private long waterUsed = 0;

	public DrinkingFountainBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.DRINKING_FOUNTAIN, pos, state);
	}

	public boolean isEnabled() { return enabled; }

	public void setEnabled(boolean value) {
		enabled = value;
		markDirty();
	}

	/** Millilitres. */
	public long getWaterUsed() { return waterUsed; }

	public void addWaterUsed(long millilitres) {
		waterUsed += millilitres;
		markDirty();
	}

	public void resetWaterUsed() {
		waterUsed = 0;
		markDirty();
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putBoolean("Disabled", !enabled);
		nbt.putLong("WaterUsed", waterUsed);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		enabled = !nbt.getBoolean("Disabled");
		waterUsed = nbt.getLong("WaterUsed");
	}
}
