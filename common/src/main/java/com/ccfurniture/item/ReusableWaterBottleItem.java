package com.ccfurniture.item;

import com.ccfurniture.util.Compat;
//#if MC >= 12100
import net.minecraft.item.tooltip.TooltipType;
//#else
import net.minecraft.client.item.TooltipContext;
//#endif
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A refillable bottle holding several drinks. Starts empty; fill it at a drinking fountain. */
public class ReusableWaterBottleItem extends Item {
	public static final int MAX_DRINKS = 5;
	private static final String KEY = "Drinks";

	public ReusableWaterBottleItem() {
		super(new Item.Settings().maxCount(1));
	}

	public static int getDrinks(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt == null ? 0 : nbt.getInt(KEY);
	}

	public static void setDrinks(ItemStack stack, int drinks) {
		NbtCompound nbt = Compat.nbtForEdit(stack);
		nbt.putInt(KEY, Math.max(0, Math.min(MAX_DRINKS, drinks)));
		Compat.setNbt(stack, nbt);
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
		ItemStack stack = user.getStackInHand(hand);
		// an empty bottle can't be drunk, so it never counts as a drink
		if (getDrinks(stack) <= 0) return TypedActionResult.pass(stack);
		return ItemUsage.consumeHeldItem(world, user, hand);
	}

	@Override
	public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
		if (!(user instanceof PlayerEntity player && player.getAbilities().creativeMode)) {
			setDrinks(stack, getDrinks(stack) - 1);
		}
		return stack;
	}

	@Override
	public boolean isItemBarVisible(ItemStack stack) { return true; }

	@Override
	public int getItemBarStep(ItemStack stack) { return Math.round(13f * getDrinks(stack) / MAX_DRINKS); }

	@Override
	public int getItemBarColor(ItemStack stack) { return 0x3FA9F5; }

	@Override
//#if MC >= 12100
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
//#else
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
//#endif
		tooltip.add(Text.translatable("tooltip.cc_furniture.drinks", getDrinks(stack), MAX_DRINKS)
			.formatted(Formatting.GRAY));
	}
}
