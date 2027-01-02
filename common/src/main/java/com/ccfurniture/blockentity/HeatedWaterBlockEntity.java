package com.ccfurniture.blockentity;

import com.ccfurniture.block.BoilingBlock;
import com.ccfurniture.util.HeatSource;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A water tank that heats up on a lit stove. Water that has boiled for a while is purified. */
public abstract class HeatedWaterBlockEntity extends WaterBlockEntity {
	private final int boilTicks;
	protected int heat;

	protected HeatedWaterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity, int boilTicks) {
		super(type, pos, state, capacity);
		this.boilTicks = boilTicks;
	}

	public boolean isBoiling() { return getCachedState().contains(BoilingBlock.BOILING) && getCachedState().get(BoilingBlock.BOILING); }

	/** The water is at a rolling boil (and so purified). */
	protected boolean fullyBoiled() { return heat >= boilTicks; }

	@Override
	public int addWater(int ml, boolean clean) {
		int before = water;
		int accepted = super.addWater(ml, clean);
		// cold water cools the rest down
		if (accepted > 0 && before > 0) heat = heat * before / water;
		return accepted;
	}

	@Override
	protected void onWaterChanged() {
		if (water == 0) heat = 0;
	}

	/** Server tick: heat up, purify, bubble. */
	protected void tickHeat(World world) {
		boolean hot = water > 0 && HeatSource.isHot(world, pos);
		if (hot) {
			if (heat < boilTicks) heat++;
			if (heat >= boilTicks && !purified) {
				purified = true;
				markDirty();
				world.playSound(null, pos, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.6f, 1.4f);
			}
		} else if (heat > 0) {
			heat--;
		}
		boolean boiling = hot && heat >= boilTicks / 2;
		BlockState state = getCachedState();
		if (state.contains(BoilingBlock.BOILING) && state.get(BoilingBlock.BOILING) != boiling) {
			world.setBlockState(pos, state.with(BoilingBlock.BOILING, boiling), 3);
		}
		if (boiling && world.getTime() % 20 == 0) {
			world.playSound(null, pos, SoundEvents.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, SoundCategory.BLOCKS, 0.4f, 1.0f);
		}
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putInt("Heat", heat);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		heat = nbt.getInt("Heat");
	}
}
