package com.ccfurniture.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

public class HeaterBlock extends ClimateUnitBlock {
//#if MC >= 12004
	public static final MapCodec<HeaterBlock> CODEC = createCodec(HeaterBlock::new);
//#endif

	public HeaterBlock(Settings settings) {
		super(settings);
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public boolean isHeater() { return true; }

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 1, 1, 11, 15, 11, 16);
	}
}
