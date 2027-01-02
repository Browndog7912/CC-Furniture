package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;

/** A fixed-size container block entity with its own inventory list (avoids the unnamed Lootable* mappings). */
public abstract class SimpleContainerBlockEntity extends ModContainerBlockEntity {
	protected DefaultedList<ItemStack> inventory;

	protected SimpleContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size) {
		super(type, pos, state);
		this.inventory = DefaultedList.ofSize(size, ItemStack.EMPTY);
	}

	@Override
	public int size() { return inventory.size(); }

	@Override
	public boolean isEmpty() {
		for (ItemStack s : inventory) {
			if (!s.isEmpty()) return false;
		}
		return true;
	}

	@Override
	public ItemStack getStack(int slot) { return inventory.get(slot); }

	@Override
	public ItemStack removeStack(int slot, int amount) {
		ItemStack result = Inventories.splitStack(inventory, slot, amount);
		if (!result.isEmpty()) markDirty();
		return result;
	}

	@Override
	public ItemStack removeStack(int slot) {
		return Inventories.removeStack(inventory, slot);
	}

	@Override
	public void setStack(int slot, ItemStack stack) {
		inventory.set(slot, stack);
		if (stack.getCount() > getMaxCountPerStack()) stack.setCount(getMaxCountPerStack());
		markDirty();
	}

	@Override
	public void clear() { inventory.clear(); }

	public boolean canPlayerUse(PlayerEntity player) {
		return Inventory.canPlayerUse(this, player);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		writeItems(nbt, inventory);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		inventory = DefaultedList.ofSize(inventory.size(), ItemStack.EMPTY);
		readItems(nbt, inventory);
	}

//#if MC >= 12100
	@Override
	protected DefaultedList<ItemStack> getHeldStacks() { return inventory; }

	@Override
	protected void setHeldStacks(DefaultedList<ItemStack> stacks) { inventory = stacks; }
//#endif
}
