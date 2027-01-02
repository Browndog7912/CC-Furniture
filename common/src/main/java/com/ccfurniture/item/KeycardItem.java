package com.ccfurniture.item;

import com.ccfurniture.util.Compat;
//#if MC >= 12100
import net.minecraft.item.tooltip.TooltipType;
//#else
import net.minecraft.client.item.TooltipContext;
//#endif
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** A keycard with its own number; any number of doors can let it in: see door/DoorAccess. */
public class KeycardItem extends Item {
	public KeycardItem() {
		super(new Item.Settings().maxCount(1));
	}

	@Nullable
	public static UUID card(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt != null && nbt.containsUuid("Card") ? nbt.getUuid("Card") : null;
	}

	/** The card's number, giving it one if it is blank. */
	public static UUID orNewCard(ItemStack stack) {
		UUID id = card(stack);
		if (id == null) {
			NbtCompound nbt = Compat.nbtForEdit(stack);
			nbt.putUuid("Card", id = UUID.randomUUID());
			Compat.setNbt(stack, nbt);
		}
		return id;
	}

	@Override
	public boolean hasGlint(ItemStack stack) { return card(stack) != null; }

	@Override
//#if MC >= 12100
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
//#else
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
//#endif
		UUID id = card(stack);
		tooltip.add(id == null ? Text.translatable("item.cc_furniture.keycard.blank").formatted(Formatting.GRAY)
			: Text.translatable("item.cc_furniture.keycard.number", id.toString().substring(0, 8)).formatted(Formatting.AQUA));
	}
}
