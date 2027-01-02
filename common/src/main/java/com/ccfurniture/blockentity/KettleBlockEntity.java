package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A 1 L kettle: boils (and so purifies) its water on a lit stove in 6 seconds. */
public class KettleBlockEntity extends HeatedWaterBlockEntity {
	public static final int CAPACITY_ML = 1000;
	public static final int BOIL_TICKS = 120;

	public KettleBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.KETTLE, pos, state, CAPACITY_ML, BOIL_TICKS);
	}

	public static void tick(World world, BlockPos pos, BlockState state, KettleBlockEntity kettle) {
		kettle.tickHeat(world);
	}
}
