package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

/** A small clock block. All the behaviour is in {@link ClockBlockEntity}. */
public class AlarmClockBlockEntity extends ClockBlockEntity {
	public AlarmClockBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.ALARM_CLOCK, pos, state);
	}
}
