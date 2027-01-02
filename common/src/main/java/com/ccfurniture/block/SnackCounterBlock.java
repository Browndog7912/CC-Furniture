package com.ccfurniture.block;

//#if MC >= 12004
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockWithEntity;
//#endif

/** A serving counter with a snack display. Stores 9 stacks, like the kitchen counter. */
public class SnackCounterBlock extends KitchenCounterBlock {
//#if MC >= 12004
	public static final MapCodec<SnackCounterBlock> CODEC = createCodec(SnackCounterBlock::new);
//#endif

	public SnackCounterBlock(Settings settings) {
		super(settings);
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif
}
