package com.ccfurniture.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;

/** Traffic cone. Decorative. */
public class TrafficConeBlock extends Block {
	private static final VoxelShape SHAPE = VoxelShapes.union(
		Block.createCuboidShape(2.5, 0, 2.5, 13.5, 1.5, 13.5),
		Block.createCuboidShape(4.5, 1.5, 4.5, 11.5, 15.5, 11.5));

	public TrafficConeBlock(Settings settings) {
		super(settings);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return SHAPE;
	}
}
