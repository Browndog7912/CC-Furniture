package com.ccfurniture.blockentity;

import com.ccfurniture.block.FryingPanBlock;
import com.ccfurniture.util.HeatSource;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.SmokingRecipe;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Optional;

/** Holds one food item and fries it on a lit stove, using the same recipes as a smoker (raw meat, fish, potatoes). */
public class FryingPanBlockEntity extends BlockEntity {
	private ItemStack food = ItemStack.EMPTY;
	private int progress;

	public FryingPanBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.FRYING_PAN, pos, state);
	}

	public boolean hasFood() { return !food.isEmpty(); }

	private static Optional<RecipeEntry<SmokingRecipe>> recipe(World world, ItemStack stack) {
		return world.getRecipeManager().getFirstMatch(RecipeType.SMOKING, new SimpleInventory(stack), world);
	}

	public static boolean canFry(World world, ItemStack stack) {
		return !stack.isEmpty() && recipe(world, stack).isPresent();
	}

	public void setFood(ItemStack stack) {
		food = stack;
		progress = 0;
		markDirty();
		syncState();
	}

	public ItemStack getFood() { return food; }

	public ItemStack takeFood() {
		ItemStack out = food;
		food = ItemStack.EMPTY;
		progress = 0;
		markDirty();
		syncState();
		return out;
	}

	private void syncState() {
		if (world == null || world.isClient) return;
		BlockState state = getCachedState();
		if (state.get(FryingPanBlock.FOOD) != hasFood()) {
			world.setBlockState(pos, state.with(FryingPanBlock.FOOD, hasFood()), 3);
		}
	}

	public static void tick(World world, BlockPos pos, BlockState state, FryingPanBlockEntity pan) {
		if (pan.food.isEmpty() || !HeatSource.isHot(world, pos)) return;
		Optional<RecipeEntry<SmokingRecipe>> recipe = recipe(world, pan.food);
		if (recipe.isEmpty()) return;
		pan.progress++;
		if (pan.progress % 20 == 0) {
			world.playSound(null, pos, SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE, SoundCategory.BLOCKS, 0.6f, 1.2f);
		}
		if (pan.progress % 10 == 0 && world instanceof ServerWorld server) {
			server.spawnParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 1, 0.1, 0.0, 0.1, 0.01);
		}
		if (pan.progress >= recipe.get().value().getCookingTime()) {
			pan.food = recipe.get().value().getResult(world.getRegistryManager()).copyWithCount(1);
			pan.progress = 0;
			world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.BLOCKS, 0.3f, 1.6f);
			pan.markDirty();
		}
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		if (!food.isEmpty()) nbt.put("Food", food.writeNbt(new NbtCompound()));
		nbt.putInt("Progress", progress);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		food = nbt.contains("Food") ? ItemStack.fromNbt(nbt.getCompound("Food")) : ItemStack.EMPTY;
		progress = nbt.getInt("Progress");
	}
}
