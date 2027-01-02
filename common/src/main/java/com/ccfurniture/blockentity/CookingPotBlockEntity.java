package com.ccfurniture.blockentity;

import com.ccfurniture.block.CookingPotBlock;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A 2 L cooking pot. On a lit stove it boils its water. With enough water and the right ingredients it cooks a
 * soup in 10 seconds (500 mL per batch, 2 servings), which is served into vanilla bowls:
 * 1 red + 1 brown mushroom make Mushroom Stew, 3 beetroots make Beetroot Soup.
 */
public class CookingPotBlockEntity extends HeatedWaterBlockEntity {
	public static final int CAPACITY_ML = 2000;
	public static final int BOIL_TICKS = 200;
	public static final int COOK_TICKS = 200;
	public static final int WATER_PER_BATCH_ML = 500;
	public static final int SERVINGS_PER_BATCH = 2;
	public static final int MAX_SERVINGS = 8;
	public static final int MAX_INGREDIENT = 8;

	public static final int NO_DISH = 0, MUSHROOM = 1, BEETROOT = 2;

	private int redMushrooms, brownMushrooms, beetroots;
	private int dish = NO_DISH;
	private int servings;
	private int cookProgress;

	public CookingPotBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.COOKING_POT, pos, state, CAPACITY_ML, BOIL_TICKS);
	}

	public int getServings() { return servings; }

	public ItemStack dishItem() {
		return switch (dish) {
			case MUSHROOM -> new ItemStack(Items.MUSHROOM_STEW);
			case BEETROOT -> new ItemStack(Items.BEETROOT_SOUP);
			default -> ItemStack.EMPTY;
		};
	}

	/** @return true if the item was taken as an ingredient */
	public boolean addIngredient(ItemStack stack) {
		if (servings > 0) return false;
		if (stack.isOf(Items.RED_MUSHROOM) && redMushrooms < MAX_INGREDIENT) redMushrooms++;
		else if (stack.isOf(Items.BROWN_MUSHROOM) && brownMushrooms < MAX_INGREDIENT) brownMushrooms++;
		else if (stack.isOf(Items.BEETROOT) && beetroots < MAX_INGREDIENT) beetroots++;
		else return false;
		markDirty();
		return true;
	}

	public static boolean isIngredient(ItemStack stack) {
		Item item = stack.getItem();
		return item == Items.RED_MUSHROOM || item == Items.BROWN_MUSHROOM || item == Items.BEETROOT;
	}

	/** Takes one serving. @return the dish, or empty if there is none. */
	public ItemStack serve() {
		if (servings <= 0) return ItemStack.EMPTY;
		ItemStack out = dishItem();
		servings--;
		if (servings == 0) dish = NO_DISH;
		markDirty();
		return out;
	}

	private int readyRecipe() {
		if (servings > 0) return NO_DISH;
		if (redMushrooms >= 1 && brownMushrooms >= 1) return MUSHROOM;
		if (beetroots >= 3) return BEETROOT;
		return NO_DISH;
	}

	public static void tick(World world, BlockPos pos, BlockState state, CookingPotBlockEntity pot) {
		pot.tickHeat(world);
		int recipe = pot.readyRecipe();
		if (recipe == NO_DISH || pot.water < WATER_PER_BATCH_ML || !pot.fullyBoiled()) {
			pot.cookProgress = 0;
			return;
		}
		pot.cookProgress++;
		if (pot.cookProgress % 40 == 0) {
			world.playSound(null, pos, SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE, SoundCategory.BLOCKS, 0.5f, 1.0f);
		}
		if (pot.cookProgress < COOK_TICKS) return;

		pot.cookProgress = 0;
		if (recipe == MUSHROOM) {
			pot.redMushrooms--;
			pot.brownMushrooms--;
		} else {
			pot.beetroots -= 3;
		}
		pot.dish = recipe;
		pot.servings = SERVINGS_PER_BATCH;
		pot.takeWater(WATER_PER_BATCH_ML);
		world.playSound(null, pos, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.8f, 1.0f);
		pot.markDirty();
	}

	@Override
	protected void onWaterChanged() {
		super.onWaterChanged();
		if (world != null && !world.isClient) {
			BlockState state = getCachedState();
			boolean filled = water > 0;
			if (state.get(CookingPotBlock.FILLED) != filled) {
				world.setBlockState(pos, state.with(CookingPotBlock.FILLED, filled), 3);
			}
		}
	}

	/** Drops the ingredients that are still in the pot. */
	public void dropIngredients(World world, BlockPos pos) {
		spawn(world, pos, Items.RED_MUSHROOM, redMushrooms);
		spawn(world, pos, Items.BROWN_MUSHROOM, brownMushrooms);
		spawn(world, pos, Items.BEETROOT, beetroots);
	}

	private static void spawn(World world, BlockPos pos, Item item, int count) {
		if (count > 0) ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(item, count));
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putInt("Red", redMushrooms);
		nbt.putInt("Brown", brownMushrooms);
		nbt.putInt("Beetroot", beetroots);
		nbt.putInt("Dish", dish);
		nbt.putInt("Servings", servings);
		nbt.putInt("Cook", cookProgress);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		redMushrooms = nbt.getInt("Red");
		brownMushrooms = nbt.getInt("Brown");
		beetroots = nbt.getInt("Beetroot");
		dish = nbt.getInt("Dish");
		servings = nbt.getInt("Servings");
		cookProgress = nbt.getInt("Cook");
	}
}
