package com.ccfurniture.block;

//#if MC >= 12004
import com.mojang.serialization.MapCodec;
//#endif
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

/** Furniture that only stands there (front desk, dining table, coffee table), facing whoever placed it. */
public class DecorBlock extends HorizontalFacingBlock {
//#if MC >= 12004
	public static final MapCodec<DecorBlock> CODEC = createCodec(settings -> new DecorBlock(settings, 16));
//#endif
	private final VoxelShape shape;

	/** @param height of the outline and collision box, in pixels */
	public DecorBlock(Settings settings, int height) {
		super(settings);
		this.shape = Block.createCuboidShape(0, 0, 0, 16, height, 16);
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
		return shape;
	}
}
