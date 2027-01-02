package com.ccfurniture.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import com.mojang.serialization.MapCodec;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

/** A smart light that sits flat on the ceiling. */
public class SmartCeilingLightBlock extends SmartLightBlock {
//#if MC >= 12004
	public static final MapCodec<SmartCeilingLightBlock> CODEC = createCodec(SmartCeilingLightBlock::new);
//#endif
	private static final VoxelShape SHAPE = createCuboidShape(3, 13.5, 3, 13, 16, 13);

	public SmartCeilingLightBlock(Settings settings) { super(settings); }

//#if MC >= 12004
	@Override
	protected MapCodec<? extends net.minecraft.block.Block> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) { return SHAPE; }

	@Override
	public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
		BlockPos above = pos.up();
		return world.getBlockState(above).isSideSolidFullSquare(world, above, Direction.DOWN);
	}

	@Override
	public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
	                                            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		if (direction == Direction.UP && !state.canPlaceAt(world, pos)) return Blocks.AIR.getDefaultState();
		return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
	}
}
