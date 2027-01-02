package com.ccfurniture.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

/** Base of the smart switch, button, motion sensor and dimmer: a small block on the side of a solid block. */
public abstract class SmartWallBlock extends Block {
	public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

	protected SmartWallBlock(Settings settings) {
		super(settings);
	}

	/** Same as FacingBlockWithEntity.rotated, for a north-facing box. */
	protected static VoxelShape rotated(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
		return switch (facing) {
			case EAST -> createCuboidShape(16 - z1, y0, x0, 16 - z0, y1, x1);
			case SOUTH -> createCuboidShape(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
			case WEST -> createCuboidShape(z0, y0, 16 - x1, z1, y1, 16 - x0);
			default -> createCuboidShape(x0, y0, z0, x1, y1, z1);
		};
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 4, 3, 13, 12, 13, 16);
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

	@Override
	public BlockState rotate(BlockState state, BlockRotation rotation) {
		return state.with(FACING, rotation.rotate(state.get(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, BlockMirror mirror) {
		return state.rotate(mirror.getRotation(state.get(FACING)));
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public boolean emitsRedstonePower(BlockState state) { return true; }
}
