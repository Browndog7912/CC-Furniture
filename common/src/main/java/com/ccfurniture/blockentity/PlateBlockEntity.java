package com.ccfurniture.blockentity;

import com.ccfurniture.block.PlateBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;

/** Holds one food item. The block state's FULL property mirrors whether there is food on the plate. */
public class PlateBlockEntity extends ModBlockEntity {
	private ItemStack food = ItemStack.EMPTY;

	public PlateBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.PLATE, pos, state);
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
			if (s.get(PlateBlock.FULL) != hasFood()) {
				world.setBlockState(pos, s.with(PlateBlock.FULL, hasFood()), 3);
			}
		}
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (!food.isEmpty()) nbt.put("Food", stackToNbt(food));
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		food = nbt.contains("Food") ? stackFromNbt(nbt.getCompound("Food")) : ItemStack.EMPTY;
	}
}
