package com.ccfurniture.item;

import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.UseAction;

/** A cold drink: drunk rather than eaten, even when not hungry. */
public class DrinkItem extends Item {
	public DrinkItem(int hunger) {
		super(new Item.Settings().maxCount(16).food(new FoodComponent.Builder()
			.hunger(hunger)
			.saturationModifier(0.3f)
			.alwaysEdible()
			.build()));
	}

	@Override
	public UseAction getUseAction(ItemStack stack) { return UseAction.DRINK; }

	@Override
	public SoundEvent getEatSound() { return SoundEvents.ENTITY_GENERIC_DRINK; }

	@Override
	public SoundEvent getDrinkSound() { return SoundEvents.ENTITY_GENERIC_DRINK; }
}
