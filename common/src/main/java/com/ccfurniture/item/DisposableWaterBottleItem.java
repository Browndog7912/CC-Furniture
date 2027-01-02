package com.ccfurniture.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

/** A single-use water bottle: drink it once and it is gone. */
public class DisposableWaterBottleItem extends Item {
	public DisposableWaterBottleItem() {
		super(new Item.Settings().maxCount(16));
	}

	@Override
	public UseAction getUseAction(ItemStack stack) { return UseAction.DRINK; }

	@Override
//#if MC >= 12100
	public int getMaxUseTime(ItemStack stack, LivingEntity user) { return 32; }
//#else
	public int getMaxUseTime(ItemStack stack) { return 32; }
//#endif

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		return ItemUsage.consumeHeldItem(world, user, hand);
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
		if (!(user instanceof PlayerEntity player && player.getAbilities().creativeMode)) stack.decrement(1);
		return stack;
	}
}
