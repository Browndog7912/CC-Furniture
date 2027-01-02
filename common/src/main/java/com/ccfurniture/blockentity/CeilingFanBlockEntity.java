package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Smart ceiling fan. Its settings live in the block state; these client-only fields drive the animation. */
public class CeilingFanBlockEntity extends ModBlockEntity {
	/** Client only: current blade angle in degrees. */
	public float spin = 0f;
	/** Client only: current speed in degrees per tick (negative when reversed). */
	public float velocity = 0f;
	/** Client only: game time of the previous frame, -1 before the first one. */
	public float lastTime = -1f;

	public CeilingFanBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CEILING_FAN, pos, state);
	}
}
