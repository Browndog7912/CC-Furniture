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

/** Wires smart lights into circuits (see LightCircuitLinking). Sneak + use in the air forgets the picked light. */
public class LightCircuitConnectorItem extends Item {
	private static final String LIGHT = "Light";
	private static final String DIMENSION = "Dimension";

	public LightCircuitConnectorItem() {
		super(new Item.Settings().maxCount(1));
	}

	public static void select(ItemStack stack, BlockPos light, String dimension) {
		NbtCompound nbt = Compat.nbtForEdit(stack);
		nbt.putLong(LIGHT, light.asLong());
		nbt.putString(DIMENSION, dimension);
		Compat.setNbt(stack, nbt);
	}

	public static void clear(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		if (nbt != null) {
			nbt.remove(LIGHT);
			nbt.remove(DIMENSION);
			Compat.setNbt(stack, nbt);
		}
	}

	@Nullable
	public static BlockPos selected(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt != null && nbt.contains(LIGHT) ? BlockPos.fromLong(nbt.getLong(LIGHT)) : null;
	}

	public static String selectedDimension(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt == null ? "" : nbt.getString(DIMENSION);
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (player.isSneaking() && selected(stack) != null) {
			if (!world.isClient) {
				clear(stack);
				player.sendMessage(Text.translatable("message.cc_furniture.circuit_cleared"), true);
			}
			return TypedActionResult.success(stack, world.isClient);
		}
		return TypedActionResult.pass(stack);
	}

	@Override
	public boolean hasGlint(ItemStack stack) { return selected(stack) != null; }

	@Override
//#if MC >= 12100
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
//#else
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
//#endif
		BlockPos light = selected(stack);
		if (light == null) {
			tooltip.add(Text.translatable("item.cc_furniture.light_circuit_connector.tooltip_none").formatted(Formatting.GRAY));
		} else {
			tooltip.add(Text.translatable("item.cc_furniture.light_circuit_connector.tooltip_selected",
				light.getX(), light.getY(), light.getZ()).formatted(Formatting.AQUA));
		}
	}
}
