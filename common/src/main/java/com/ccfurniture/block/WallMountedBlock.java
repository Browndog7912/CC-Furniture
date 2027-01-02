package com.ccfurniture.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

/** A block that hangs on the side of a solid block and falls off when that block is removed. */
public abstract class WallMountedBlock extends FacingBlockWithEntity {
	protected WallMountedBlock(Settings settings) {
		super(settings);
	}

	@Override
	public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
		Direction facing = state.get(FACING);
		BlockPos wall = pos.offset(facing.getOpposite());
		return world.getBlockState(wall).isSideSolidFullSquare(world, wall, facing);
	}

	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		for (Direction direction : ctx.getPlacementDirections()) {
			if (!direction.getAxis().isHorizontal()) continue;
			BlockState state = getDefaultState().with(FACING, direction.getOpposite());
			if (state.canPlaceAt(ctx.getWorld(), ctx.getBlockPos())) return state;
		}
		return null;
	}

	@Override
	public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
	                                            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		if (direction == state.get(FACING).getOpposite() && !state.canPlaceAt(world, pos)) {
			return Blocks.AIR.getDefaultState();
		}
		return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
	}
}
