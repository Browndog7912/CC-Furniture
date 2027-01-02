package com.ccfurniture.util;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import org.jetbrains.annotations.Nullable;

/** What the washing machine does: everything the dishwasher does, plus dyed wool, carpets and beds turn white. */
public final class LaundryHelper {
	/** @return the washed stack, or null when there was nothing to wash off. */
	@Nullable
	public static ItemStack wash(ItemStack stack) {
		if (stack.isEmpty()) return null;
		Item white = null;
		if (stack.isIn(ItemTags.WOOL) && !stack.isOf(Items.WHITE_WOOL)) white = Items.WHITE_WOOL;
		else if (stack.isIn(ItemTags.WOOL_CARPETS) && !stack.isOf(Items.WHITE_CARPET)) white = Items.WHITE_CARPET;
		else if (stack.isIn(ItemTags.BEDS) && !stack.isOf(Items.WHITE_BED)) white = Items.WHITE_BED;
		if (white == null) return WashingHelper.wash(stack);
		return Compat.withItem(stack, white);
	}

	private LaundryHelper() {}
}
