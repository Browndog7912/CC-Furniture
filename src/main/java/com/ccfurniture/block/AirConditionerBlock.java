package com.ccfurniture.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

public class AirConditionerBlock extends ClimateUnitBlock {
	public static final MapCodec<AirConditionerBlock> CODEC = createCodec(AirConditionerBlock::new);

	public AirConditionerBlock(Settings settings) {
		super(settings);
	}

	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }

	@Override
	public boolean isHeater() { return false; }

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 0, 7, 9, 16, 15, 16);
	}
}
