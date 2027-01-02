package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/** The hood's clock settings (time source and 12/24 hour) live in {@link ClockBlockEntity}. */
public class KitchenHoodBlockEntity extends ClockBlockEntity {
	public KitchenHoodBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.KITCHEN_HOOD, pos, state);
	}
}
