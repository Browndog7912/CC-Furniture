package com.ccfurniture.blockentity;

import com.ccfurniture.block.MugBlock;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

/** A mug: holds 250 mL of water, or one coffee. The block state shows which. */
public class MugBlockEntity extends WaterBlockEntity {
	public static final int CAPACITY_ML = 250;
	private boolean coffee;

	public MugBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.MUG, pos, state, CAPACITY_ML);
	}

	public boolean hasCoffee() { return coffee; }

	@Override
	protected boolean acceptsWater(boolean clean) { return !coffee; }

	@Override
	public int roomMl(boolean purified) { return coffee ? 0 : capacityMl() - waterMl(); }

	public boolean setCoffee(boolean value) {
		if (value && (water > 0 || coffee)) return false;
		coffee = value;
		markDirty();
		syncState();
		return true;
	}

	@Override
	protected void onWaterChanged() { syncState(); }

	private void syncState() {
		if (world == null || world.isClient) return;
		MugBlock.Content content = water > 0 ? MugBlock.Content.WATER : coffee ? MugBlock.Content.COFFEE : MugBlock.Content.EMPTY;
		BlockState state = getCachedState();
		if (state.get(MugBlock.CONTENT) != content) {
			world.setBlockState(pos, state.with(MugBlock.CONTENT, content), 3);
		}
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putBoolean("Coffee", coffee);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		coffee = nbt.getBoolean("Coffee");
	}
}
