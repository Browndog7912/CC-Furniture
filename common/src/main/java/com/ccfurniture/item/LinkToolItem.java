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

/**
 * Links air conditioners and heaters to a thermostat, and screens to a restaurant server: right-click the thermostat
 * or server, then each thing to link. The selection is kept on the tool.
 */
public class LinkToolItem extends Item {
	public static final String THERMOSTAT = "thermostat";
	public static final String RESTAURANT = "restaurant";
	public static final String HOTEL = "hotel";

	public LinkToolItem() {
		super(new Item.Settings().maxCount(1));
	}

	/** Selects a thermostat or server; selecting the selected one again forgets it. @return true if now selected */
	public static boolean select(ItemStack stack, String kind, World world, BlockPos pos) {
		if (pos.equals(selected(stack, kind, world))) {
			NbtCompound nbt = Compat.nbtForEdit(stack);
			nbt.remove("Kind");
			Compat.setNbt(stack, nbt);
			return false;
		}
		NbtCompound nbt = Compat.nbtForEdit(stack);
		nbt.putString("Kind", kind);
		nbt.putLong("Pos", pos.asLong());
		nbt.putString("Dimension", world.getRegistryKey().getValue().toString());
		Compat.setNbt(stack, nbt);
		return true;
	}

	/** The selected block of this kind in this world, or null. */
	@Nullable
	public static BlockPos selected(ItemStack stack, String kind, World world) {
		NbtCompound nbt = Compat.getNbt(stack);
		if (nbt == null || !nbt.getString("Kind").equals(kind)
			|| !nbt.getString("Dimension").equals(world.getRegistryKey().getValue().toString())) {
			return null;
		}
		return BlockPos.fromLong(nbt.getLong("Pos"));
	}

	@Override
	public boolean hasGlint(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt != null && nbt.contains("Kind");
	}

	@Override
//#if MC >= 12100
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
//#else
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
//#endif
		if (!hasGlint(stack)) {
			tooltip.add(Text.translatable("item.cc_furniture.link_tool.none").formatted(Formatting.GRAY));
			return;
		}
		NbtCompound nbt = Compat.getNbt(stack);
		BlockPos p = BlockPos.fromLong(nbt.getLong("Pos"));
		tooltip.add(Text.translatable("item.cc_furniture.link_tool." + nbt.getString("Kind"), p.getX(), p.getY(), p.getZ())
			.formatted(Formatting.AQUA));
	}
}
