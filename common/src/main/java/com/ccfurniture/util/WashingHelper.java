package com.ccfurniture.util;

import net.minecraft.block.Blocks;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.item.BannerItem;
import net.minecraft.item.BlockItem;
//#if MC >= 12100
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BannerPatternsComponent;
//#else
import net.minecraft.item.DyeableItem;
//#endif
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import org.jetbrains.annotations.Nullable;

/** What "washing" does: strips dye from leather gear and shulker boxes, and patterns from banners. */
public final class WashingHelper {
	/** @return the washed stack, or null when there was nothing to wash off. */
	@Nullable
	public static ItemStack wash(ItemStack stack) {
		if (stack.isEmpty()) return null;

//#if MC >= 12100
		if (stack.contains(DataComponentTypes.DYED_COLOR)) {
			ItemStack out = stack.copy();
			out.remove(DataComponentTypes.DYED_COLOR);
			return out;
		}

//#else
		if (stack.getItem() instanceof DyeableItem dyeable && dyeable.hasColor(stack)) {
			ItemStack out = stack.copy();
			dyeable.removeColor(out);
			return out;
		}

//#endif
		if (stack.getItem() instanceof BlockItem blockItem
			&& blockItem.getBlock() instanceof ShulkerBoxBlock shulker
			&& shulker.getColor() != null) {
			return Compat.withItem(stack, Blocks.SHULKER_BOX.asItem());
		}

//#if MC >= 12100
		if (stack.getItem() instanceof BannerItem) {
			BannerPatternsComponent patterns = stack.get(DataComponentTypes.BANNER_PATTERNS);
			if (patterns != null && !patterns.layers().isEmpty()) {
				ItemStack out = stack.copy();
				out.remove(DataComponentTypes.BANNER_PATTERNS);
				return out;
			}
		}
//#else
		if (stack.getItem() instanceof BannerItem) {
			NbtCompound be = stack.getSubNbt("BlockEntityTag");
			if (be != null && be.contains("Patterns", NbtElement.LIST_TYPE)) {
				ItemStack out = stack.copy();
				NbtCompound outBe = out.getSubNbt("BlockEntityTag");
				outBe.remove("Patterns");
				if (outBe.isEmpty()) out.removeSubNbt("BlockEntityTag");
				return out;
			}
		}
//#endif
		return null;
	}

	private WashingHelper() {}
}
