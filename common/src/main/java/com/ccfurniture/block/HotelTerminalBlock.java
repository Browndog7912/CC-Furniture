package com.ccfurniture.block;

//#if MC >= 12004
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockWithEntity;
//#endif
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** Check-in POS Terminal: staff check guests in and out and hand out cards. */
public class HotelTerminalBlock extends HotelKioskBlock {
//#if MC >= 12004
	public static final MapCodec<HotelTerminalBlock> CODEC = createCodec(HotelTerminalBlock::new);
//#endif

	public HotelTerminalBlock(Settings settings) {
		super(settings);
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 2, 0, 3, 14, 12, 13);
	}
}
