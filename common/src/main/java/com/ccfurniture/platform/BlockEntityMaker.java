package com.ccfurniture.platform;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

public interface BlockEntityMaker<T extends BlockEntity> {
	T create(BlockPos pos, BlockState state);
}
