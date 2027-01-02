package com.ccfurniture.block;

import com.ccfurniture.blockentity.CounterScreenBlockEntity;
//#if MC >= 12004
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockWithEntity;
//#endif
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** A tablet on a pedestal where customers order takeaway and pay for it themselves. */
public class OrderingTabletBlock extends TableScreenBlock {
//#if MC >= 12004
	public static final MapCodec<OrderingTabletBlock> CODEC = createCodec(OrderingTabletBlock::new);
//#endif

	public OrderingTabletBlock(Settings settings) {
		super(settings);
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 2.5, 0, 4, 13.5, 14, 12);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new CounterScreenBlockEntity(pos, state);
	}
}
