package com.ccfurniture.util;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
//#if MC >= 12100
import net.minecraft.text.TextCodecs;
//#endif
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.SmokingRecipe;
import net.minecraft.world.World;
import java.util.Optional;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
//#if MC >= 12002
import net.minecraft.recipe.RecipeEntry;
//#endif
//#if MC >= 12100
import net.minecraft.recipe.input.SingleStackRecipeInput;
//#else
import net.minecraft.inventory.SimpleInventory;
//#endif
//#if MC >= 12100
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.potion.Potions;
import net.minecraft.util.ItemActionResult;
//#else
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
//#endif

/** Small operations whose API differs between the supported Minecraft versions. */
public final class Compat {
	public static Identifier id(String namespace, String path) {
		//#if MC >= 12100
		return Identifier.of(namespace, path);
		//#else
		return new Identifier(namespace, path);
		//#endif
	}

	/** Parses "namespace:path". */
	public static Identifier id(String text) {
		//#if MC >= 12100
		return Identifier.of(text);
		//#else
		return new Identifier(text);
		//#endif
	}

	/** The mod data kept on a stack, or null. Call {@link #setNbt} after changing it. */
	@Nullable
	public static NbtCompound getNbt(ItemStack stack) {
		//#if MC >= 12100
		NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
		return data == null ? null : data.copyNbt();
		//#else
		return stack.getNbt();
		//#endif
	}

	/** Like {@link #getNbt}, but never null. Call {@link #setNbt} after changing it. */
	public static NbtCompound nbtForEdit(ItemStack stack) {
		NbtCompound nbt = getNbt(stack);
		return nbt == null ? new NbtCompound() : nbt;
	}

	public static void setNbt(ItemStack stack, NbtCompound nbt) {
		//#if MC >= 12100
		NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt);
		//#else
		stack.setNbt(nbt);
		//#endif
	}

	/** A copy of the stack turned into another item, keeping its data. */
	public static ItemStack withItem(ItemStack stack, net.minecraft.item.Item item) {
		//#if MC >= 12100
		return stack.copyComponentsToNewStack(item, stack.getCount());
		//#else
		ItemStack out = new ItemStack(item, stack.getCount());
		if (stack.hasNbt()) out.setNbt(stack.getNbt().copy());
		return out;
		//#endif
	}

	/** Same item with the same data, so the two can stack. */
	public static boolean canCombine(ItemStack a, ItemStack b) {
		//#if MC >= 12100
		return ItemStack.areItemsAndComponentsEqual(a, b);
		//#else
		return ItemStack.canCombine(a, b);
		//#endif
	}

	public static ItemStack waterBottle() {
		//#if MC >= 12100
		return PotionContentsComponent.createStack(Items.POTION, Potions.WATER);
		//#else
		return PotionUtil.setPotion(new ItemStack(Items.POTION), Potions.WATER);
		//#endif
	}

	public static boolean isWaterBottle(ItemStack stack) {
		if (!stack.isOf(Items.POTION)) return false;
		//#if MC >= 12100
		PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
		return contents != null && contents.matches(Potions.WATER);
		//#else
		return PotionUtil.getPotion(stack) == Potions.WATER;
		//#endif
	}

	public static boolean isFood(ItemStack stack) {
		//#if MC >= 12100
		return stack.contains(DataComponentTypes.FOOD);
		//#else
		return stack.isFood();
		//#endif
	}

	/** The smoker recipe that takes this stack. */
	public static Optional<SmokingRecipe> smoking(World world, ItemStack stack) {
		//#if MC >= 12100
		return world.getRecipeManager().getFirstMatch(RecipeType.SMOKING, new SingleStackRecipeInput(stack), world)
			.map(RecipeEntry::value);
		//#elif MC >= 12002
		return world.getRecipeManager().getFirstMatch(RecipeType.SMOKING, new SimpleInventory(stack), world)
			.map(RecipeEntry::value);
		//#else
		return world.getRecipeManager().getFirstMatch(RecipeType.SMOKING, new SimpleInventory(stack), world);
		//#endif
	}

	public static void writeText(PacketByteBuf buf, Text text) {
		//#if MC >= 12100
		buf.encodeAsJson(TextCodecs.CODEC, text);
		//#else
		buf.writeText(text);
		//#endif
	}

	public static Text readText(PacketByteBuf buf) {
		//#if MC >= 12100
		return buf.decodeAsJson(TextCodecs.CODEC);
		//#else
		return buf.readText();
		//#endif
	}

	@Nullable
	public static FoodComponent food(ItemStack stack) {
		//#if MC >= 12100
		return stack.get(DataComponentTypes.FOOD);
		//#else
		return stack.getItem().getFoodComponent();
		//#endif
	}

	/** Eats one item of a stack that has {@link #food}. */
	public static void eat(PlayerEntity player, World world, ItemStack stack) {
		//#if MC >= 12100
		player.eatFood(world, stack, food(stack));
		//#else
		player.eatFood(world, stack);
		//#endif
	}

	public static int cookingTime(SmokingRecipe recipe) {
		//#if MC >= 12002
		return recipe.getCookingTime();
		//#else
		return recipe.getCookTime();
		//#endif
	}

	public static ItemStack result(SmokingRecipe recipe, World world) {
		//#if MC >= 12002
		return recipe.getResult(world.getRegistryManager()).copy();
		//#else
		return recipe.getOutput(world.getRegistryManager()).copy();
		//#endif
	}

	//#if MC >= 12100
	/** 1.21 asks blocks about the held item first; our blocks handle both in one method. */
	public static ItemActionResult itemResult(ActionResult result) {
		return switch (result) {
			case SUCCESS, SUCCESS_NO_ITEM_USED -> ItemActionResult.SUCCESS;
			case CONSUME -> ItemActionResult.CONSUME;
			case CONSUME_PARTIAL -> ItemActionResult.CONSUME_PARTIAL;
			case FAIL -> ItemActionResult.FAIL;
			case PASS -> ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		};
	}
	//#endif

	private Compat() {}
}
