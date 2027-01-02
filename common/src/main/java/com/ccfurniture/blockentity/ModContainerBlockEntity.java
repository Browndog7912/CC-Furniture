package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
//#if MC >= 12100
import net.minecraft.registry.RegistryWrapper;
//#endif

/**
 * The same as {@link ModBlockEntity} for block entities with a container. It gives saving and loading one signature on every Minecraft version: override
 * {@link #writeData}, {@link #readData} and, for data the client needs, {@link #initialData}.
 */
public abstract class ModContainerBlockEntity extends LockableContainerBlockEntity {
	//#if MC >= 12100
	/** Set while saving or loading; item stacks need it. */
	private RegistryWrapper.WrapperLookup registries;
	//#endif

	protected ModContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	protected void writeData(NbtCompound nbt) {}

	public void readData(NbtCompound nbt) {}

	/** What is sent to clients when the chunk loads or the block entity updates. */
	protected NbtCompound initialData() {
		return new NbtCompound();
	}

	/** Everything {@link #writeData} saves. */
	protected NbtCompound fullData() {
		NbtCompound nbt = new NbtCompound();
		writeData(nbt);
		return nbt;
	}

	//#if MC >= 12100
	@Override
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
		super.writeNbt(nbt, lookup);
		registries = lookup;
		writeData(nbt);
	}

	@Override
	protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
		super.readNbt(nbt, lookup);
		registries = lookup;
		readData(nbt);
	}

	@Override
	public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup lookup) {
		registries = lookup;
		return initialData();
	}

	private RegistryWrapper.WrapperLookup registries() {
		return world != null ? world.getRegistryManager() : registries;
	}
	//#else
	@Override
	protected void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		writeData(nbt);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		readData(nbt);
	}

	@Override
	public NbtCompound toInitialChunkDataNbt() {
		return initialData();
	}
	//#endif

	protected NbtCompound stackToNbt(ItemStack stack) {
		//#if MC >= 12100
		return (NbtCompound) stack.encodeAllowEmpty(registries());
		//#else
		return stack.writeNbt(new NbtCompound());
		//#endif
	}

	protected ItemStack stackFromNbt(NbtCompound nbt) {
		//#if MC >= 12100
		return nbt.isEmpty() ? ItemStack.EMPTY : ItemStack.fromNbtOrEmpty(registries(), nbt);
		//#else
		return ItemStack.fromNbt(nbt);
		//#endif
	}

	protected NbtCompound writeItems(NbtCompound nbt, DefaultedList<ItemStack> items) {
		//#if MC >= 12100
		return Inventories.writeNbt(nbt, items, registries());
		//#else
		return Inventories.writeNbt(nbt, items);
		//#endif
	}

	protected void readItems(NbtCompound nbt, DefaultedList<ItemStack> items) {
		//#if MC >= 12100
		Inventories.readNbt(nbt, items, registries());
		//#else
		Inventories.readNbt(nbt, items);
		//#endif
	}
}
