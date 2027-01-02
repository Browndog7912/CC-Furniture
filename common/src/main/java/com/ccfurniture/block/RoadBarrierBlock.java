package com.ccfurniture.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** Striped road barrier. Barriers side by side form one line. Like a fence, it cannot be jumped over. */
public class RoadBarrierBlock extends HorizontalFacingBlock {
//#if MC >= 12004
	public static final MapCodec<RoadBarrierBlock> CODEC = createCodec(RoadBarrierBlock::new);
//#endif
	private static final VoxelShape NS = Block.createCuboidShape(0, 0, 3, 16, 16, 13);
	private static final VoxelShape EW = Block.createCuboidShape(3, 0, 0, 13, 16, 16);
	private static final VoxelShape NS_COLLISION = Block.createCuboidShape(0, 0, 6.5, 16, 24, 9.5);
	private static final VoxelShape EW_COLLISION = Block.createCuboidShape(6.5, 0, 0, 9.5, 24, 16);

	public RoadBarrierBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends HorizontalFacingBlock> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return state.get(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return state.get(FACING).getAxis() == Direction.Axis.Z ? NS_COLLISION : EW_COLLISION;
	}
}
