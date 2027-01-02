package com.ccfurniture.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import com.mojang.serialization.MapCodec;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

/** A smart light that hangs on the side of a solid block. */
public class SmartWallLightBlock extends SmartLightBlock {
//#if MC >= 12004
	public static final MapCodec<SmartWallLightBlock> CODEC = createCodec(SmartWallLightBlock::new);
//#endif

	public SmartWallLightBlock(Settings settings) { super(settings); }

//#if MC >= 12004
	@Override
	protected MapCodec<? extends net.minecraft.block.Block> getCodec() { return CODEC; }
//#endif

	/** Same as FacingBlockWithEntity.rotated, for a north-facing box. */
	private static VoxelShape rotated(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
		return switch (facing) {
			case EAST -> createCuboidShape(16 - z1, y0, x0, 16 - z0, y1, x1);
			case SOUTH -> createCuboidShape(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
			case WEST -> createCuboidShape(z0, y0, 16 - x1, z1, y1, 16 - x0);
			default -> createCuboidShape(x0, y0, z0, x1, y1, z1);
		};
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 4, 4, 12, 12, 12, 16);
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
		if (direction == state.get(FACING).getOpposite() && !state.canPlaceAt(world, pos)) return Blocks.AIR.getDefaultState();
		return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
	}
}
