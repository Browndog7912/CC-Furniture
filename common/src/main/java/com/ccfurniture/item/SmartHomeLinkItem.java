package com.ccfurniture.item;

import com.ccfurniture.util.Compat;
//#if MC >= 12100
import net.minecraft.item.tooltip.TooltipType;
//#else
import net.minecraft.client.item.TooltipContext;
//#endif
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Smart Home Link. Use it on a smart home server to select it, then on devices and home views to link them
 * (see SmartHomeLinking). Sneak + use in the air forgets the selected server.
 */
public class SmartHomeLinkItem extends Item {
	private static final String SERVER = "Server";
	private static final String DIMENSION = "Dimension";

	public SmartHomeLinkItem() {
		super(new Item.Settings().maxCount(1));
	}

	public static void select(ItemStack stack, BlockPos server, String dimension) {
		NbtCompound nbt = Compat.nbtForEdit(stack);
		nbt.putLong(SERVER, server.asLong());
		nbt.putString(DIMENSION, dimension);
		Compat.setNbt(stack, nbt);
	}

	public static void clear(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		if (nbt != null) {
			nbt.remove(SERVER);
			nbt.remove(DIMENSION);
			Compat.setNbt(stack, nbt);
		}
	}

	@Nullable
	public static BlockPos selectedServer(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt != null && nbt.contains(SERVER) ? BlockPos.fromLong(nbt.getLong(SERVER)) : null;
	}

	public static String selectedDimension(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt == null ? "" : nbt.getString(DIMENSION);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (player.isSneaking() && selectedServer(stack) != null) {
			if (!world.isClient) {
				clear(stack);
				player.sendMessage(Text.translatable("message.cc_furniture.home_link_cleared"), true);
			}
			return TypedActionResult.success(stack, world.isClient);
		}
		return TypedActionResult.pass(stack);
	}

	@Override
	public boolean hasGlint(ItemStack stack) { return selectedServer(stack) != null; }

	@Override
//#if MC >= 12100
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
//#else
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
//#endif
		BlockPos server = selectedServer(stack);
		if (server == null) {
			tooltip.add(Text.translatable("item.cc_furniture.smart_home_link.tooltip_none").formatted(Formatting.GRAY));
		} else {
			tooltip.add(Text.translatable("item.cc_furniture.smart_home_link.tooltip_selected",
				server.getX(), server.getY(), server.getZ()).formatted(Formatting.AQUA));
		}
	}
}
