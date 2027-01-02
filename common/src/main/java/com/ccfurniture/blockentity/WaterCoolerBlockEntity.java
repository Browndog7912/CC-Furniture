package com.ccfurniture.blockentity;

import com.ccfurniture.util.WaterInteractions;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/** The cooler's reservoir. With Tough As Nails it only takes purified water. */
public class WaterCoolerBlockEntity extends WaterBlockEntity {
	public static final int CAPACITY_ML = 12000;

	public WaterCoolerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.WATER_COOLER, pos, state, CAPACITY_ML);
	}

	@Override
	protected boolean acceptsWater(boolean clean) { return WaterInteractions.safe(clean); }

	@Override
	public int roomMl(boolean purified) { return acceptsWater(purified) ? capacityMl() - waterMl() : 0; }
}
