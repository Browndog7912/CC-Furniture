package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Holds no data; exists so computers can attach. */
public class FloorLampBlockEntity extends ModBlockEntity {
	public FloorLampBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.FLOOR_LAMP, pos, state);
	}
}
