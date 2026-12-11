package com.ccfurniture.blockentity;

import com.ccfurniture.block.BowlBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

/** Holds one food item. The block state's FULL property mirrors whether there is food in the bowl. */
public class BowlBlockEntity extends BlockEntity {
	private ItemStack food = ItemStack.EMPTY;

	public BowlBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.BOWL, pos, state);
	}

	public boolean hasFood() { return !food.isEmpty(); }

	public ItemStack getFood() { return food; }

	public void setFood(ItemStack stack) {
		this.food = stack;
		markDirty();
		syncState();
	}

	/** Removes and returns the food. */
	public ItemStack takeFood() {
		ItemStack out = food;
		food = ItemStack.EMPTY;
		markDirty();
		syncState();
		return out;
	}

	private void syncState() {
		if (world != null && !world.isClient) {
			BlockState s = getCachedState();
			if (s.get(BowlBlock.FULL) != hasFood()) {
				world.setBlockState(pos, s.with(BowlBlock.FULL, hasFood()), 3);
			}
		}
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		if (!food.isEmpty()) nbt.put("Food", food.writeNbt(new NbtCompound()));
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		food = nbt.contains("Food") ? ItemStack.fromNbt(nbt.getCompound("Food")) : ItemStack.EMPTY;
	}
}
