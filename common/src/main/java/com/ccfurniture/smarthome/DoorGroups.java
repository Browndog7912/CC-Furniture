package com.ccfurniture.smarthome;

import com.ccfurniture.block.LockedSmartDoorBlock;
import com.ccfurniture.block.SmartDoorBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Smart doors of the same kind that stand side by side and face the same way are one device to the smart home.
 * Positions are always lower halves.
 */
public final class DoorGroups {
	public static final int MAX = 8;

	/** The door at {@code start} and every door joined to it; just {@code start} if it isn't a smart door. */
	public static List<BlockPos> of(World world, BlockPos start) {
		List<BlockPos> group = new ArrayList<>();
		group.add(start.toImmutable());
		BlockState first = world.getBlockState(start);
		if (!(first.getBlock() instanceof SmartDoorBlock)) return group;
		Direction facing = first.get(DoorBlock.FACING);
		Direction[] sides = {facing.rotateYClockwise(), facing.rotateYCounterclockwise()};
		for (int i = 0; i < group.size(); i++) {
			for (Direction side : sides) {
				BlockPos next = group.get(i).offset(side);
				if (group.size() >= MAX || group.contains(next) || !world.isChunkLoaded(next)) continue;
				BlockState state = world.getBlockState(next);
				if (state.isOf(first.getBlock()) && state.get(DoorBlock.FACING) == facing
					&& state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
					group.add(next);
				}
			}
		}
		return group;
	}

	public static boolean anyOpen(World world, BlockPos start) {
		for (BlockPos p : of(world, start)) {
			BlockState state = world.getBlockState(p);
			if (state.getBlock() instanceof SmartDoorBlock && state.get(DoorBlock.OPEN)) return true;
		}
		return false;
	}

	/** Locked only if every door is. */
	public static boolean allLocked(World world, BlockPos start) {
		for (BlockPos p : of(world, start)) {
			BlockState state = world.getBlockState(p);
			if (!(state.getBlock() instanceof LockedSmartDoorBlock) || !state.get(LockedSmartDoorBlock.LOCKED)) return false;
		}
		return true;
	}

	public static void setOpen(World world, BlockPos start, boolean open) {
		for (BlockPos p : of(world, start)) {
			BlockState state = world.getBlockState(p);
			if (state.getBlock() instanceof SmartDoorBlock door && door.isOpen(state) != open) {
				door.setOpen(null, world, state, p, open);
			}
		}
	}

	private DoorGroups() {}
}
