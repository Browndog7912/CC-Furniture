package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Holds no data; exists so computers can attach. */
public class BlindsBlockEntity extends ModBlockEntity {
	public BlindsBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.BLINDS, pos, state);
	}
}
