package com.ccfurniture.blockentity;

import com.ccfurniture.block.WaterTapBlock;
import com.ccfurniture.util.WaterContainer;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** While the tap is on it pours (unpurified) water into whatever water container is directly below it. */
public class WaterTapBlockEntity extends ModBlockEntity {
	public static final int POUR_ML = 100;

	public WaterTapBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.WATER_TAP, pos, state);
	}

	public static void tick(World world, BlockPos pos, BlockState state, WaterTapBlockEntity tap) {
		if (!state.get(WaterTapBlock.ON)) return;
		long time = world.getTime();
		if (time % 40 == 0) {
			world.playSound(null, pos, SoundEvents.BLOCK_WATER_AMBIENT, SoundCategory.BLOCKS, 0.3f, 1.4f);
		}
		if (time % 10 == 0 && world.getBlockEntity(pos.down()) instanceof WaterContainer below) {
			below.addWater(POUR_ML, false);
		}
	}
}
