package com.ccfurniture.platform;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Runs before a player breaks a block. Returning false keeps the block. */
public interface BreakHandler {
	boolean canBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, BlockEntity blockEntity);
}
