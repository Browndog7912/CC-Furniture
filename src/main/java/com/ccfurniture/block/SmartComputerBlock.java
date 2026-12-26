package com.ccfurniture.block;

import com.ccfurniture.blockentity.SmartComputerBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** The Smart Computer Peripheral: put it next to a CC: Tweaked computer and link it to a smart home as a device. */
public class SmartComputerBlock extends BlockWithEntity {
	public static final MapCodec<SmartComputerBlock> CODEC = createCodec(SmartComputerBlock::new);

	public SmartComputerBlock(Settings settings) {
		super(settings);
	}

	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }

	@Override
	public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new SmartComputerBlockEntity(pos, state);
	}
}
