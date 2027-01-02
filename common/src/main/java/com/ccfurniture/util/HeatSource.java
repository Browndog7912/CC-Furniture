package com.ccfurniture.util;

import com.ccfurniture.block.GrillBlock;
import com.ccfurniture.block.StoveBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.CampfireBlock;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Cookware heats up when it stands on a lit stove, grill or campfire. */
public final class HeatSource {
	public static boolean isHot(World world, BlockPos cookware) {
		BlockState below = world.getBlockState(cookware.down());
		if (!(below.getBlock() instanceof StoveBlock || below.getBlock() instanceof GrillBlock
			|| below.getBlock() instanceof CampfireBlock)) return false;
		return below.contains(Properties.LIT) && below.get(Properties.LIT);
	}

	private HeatSource() {}
}
