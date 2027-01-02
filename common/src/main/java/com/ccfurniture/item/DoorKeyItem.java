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
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** A key, cut for one locked smart door (or a set of side by side ones): see door/DoorAccess. */
public class DoorKeyItem extends Item {
	public DoorKeyItem() {
		super(new Item.Settings().maxCount(1));
	}

	@Nullable
	public static UUID lock(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt != null && nbt.containsUuid("Lock") ? nbt.getUuid("Lock") : null;
	}

	public static void cut(ItemStack stack, UUID lock, BlockPos door) {
		NbtCompound nbt = Compat.nbtForEdit(stack);
		nbt.putUuid("Lock", lock);
		nbt.putLong("Door", door.asLong());
		Compat.setNbt(stack, nbt);
	}

	@Override
	public boolean hasGlint(ItemStack stack) { return lock(stack) != null; }

	@Override
//#if MC >= 12100
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
//#else
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
//#endif
		if (lock(stack) == null) {
			tooltip.add(Text.translatable("item.cc_furniture.door_key.blank").formatted(Formatting.GRAY));
			return;
		}
		BlockPos p = BlockPos.fromLong(Compat.getNbt(stack).getLong("Door"));
		tooltip.add(Text.translatable("item.cc_furniture.door_key.cut", p.getX(), p.getY(), p.getZ()).formatted(Formatting.AQUA));
	}
}
