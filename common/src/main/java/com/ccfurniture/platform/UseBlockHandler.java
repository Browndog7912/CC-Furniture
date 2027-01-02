package com.ccfurniture.platform;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.world.World;

/** Runs before a block is used. Anything but PASS stops the normal interaction. */
public interface UseBlockHandler {
	ActionResult use(PlayerEntity player, World world, Hand hand, BlockHitResult hit);
}
