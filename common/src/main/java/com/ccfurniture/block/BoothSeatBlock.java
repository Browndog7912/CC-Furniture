package com.ccfurniture.block;

//#if MC >= 12004
import com.mojang.serialization.MapCodec;
import net.minecraft.block.HorizontalFacingBlock;
//#endif
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/** A full-width bench with a tall back; side by side they make one booth. Sits like the armchair. */
public class BoothSeatBlock extends ArmchairBlock {
//#if MC >= 12004
	public static final MapCodec<BoothSeatBlock> CODEC = createCodec(BoothSeatBlock::new);
//#endif

	public BoothSeatBlock(Settings settings) {
		super(settings);
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends HorizontalFacingBlock> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		VoxelShape seat = Block.createCuboidShape(0, 0, 0, 16, 7, 16);
		Direction facing = state.get(FACING);
		VoxelShape back = switch (facing) {
			case EAST -> Block.createCuboidShape(0, 7, 0, 4, 16, 16);
			case SOUTH -> Block.createCuboidShape(0, 7, 0, 16, 16, 4);
			case WEST -> Block.createCuboidShape(12, 7, 0, 16, 16, 16);
			default -> Block.createCuboidShape(0, 7, 12, 16, 16, 16);
		};
		return VoxelShapes.union(seat, back);
	}
}
