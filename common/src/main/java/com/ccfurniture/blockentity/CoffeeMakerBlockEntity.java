package com.ccfurniture.blockentity;

import net.minecraft.util.collection.DefaultedList;
import net.minecraft.text.Text;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.item.Items;
import net.minecraft.item.Item;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import com.ccfurniture.screen.MachineScreenHandler;
import com.ccfurniture.screen.MachineKind;
import com.ccfurniture.screen.Machine;
import com.ccfurniture.block.CoffeeMakerBlock;
import com.ccfurniture.item.ModItems;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Coffee maker. Fill it with a water bucket (4 brews) and cocoa beans (1 bean per brew).
 * A brew takes 5 seconds and makes 2 cups, up to 8 waiting cups.
 */
public class CoffeeMakerBlockEntity extends ModBlockEntity implements Machine {
	public static final int MAX_WATER = 4;
	public static final int MAX_BEANS = 16;
	public static final int MAX_CUPS = 8;
	public static final int CUPS_PER_BREW = 2;
	public static final int BREW_TICKS = 100;

	private int water, progress;
	/** Water bucket in / empty bucket out, beans, finished cups. Not exposed to hoppers. */
	private final SimpleInventory items = new SimpleInventory(3);
	private boolean wasPowered = false;

	public CoffeeMakerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.COFFEE_MAKER, pos, state);
		items.addListener(inv -> markDirty());
	}

	public int getWater() { return water; }
	public int getBeans() { return items.getStack(MachineKind.COFFEE_BEANS).getCount(); }
	public int getCups() { return items.getStack(MachineKind.COFFEE_CUPS).getCount(); }
	public int getProgress() { return progress; }
	public boolean isBrewing() { return getCachedState().get(CoffeeMakerBlock.RUNNING); }

	public boolean fillWater() {
		if (water >= MAX_WATER) return false;
		water = MAX_WATER;
		markDirty();
		return true;
	}

	/** @return how many beans were accepted. */
	public int addBeans(int count) {
		int n = Math.max(0, Math.min(count, MAX_BEANS - getBeans()));
		if (n > 0) setCount(MachineKind.COFFEE_BEANS, Items.COCOA_BEANS, getBeans() + n);
		return n;
	}

	public boolean start() {
		if (world == null || world.isClient || status() != Status.READY) {
			return false;
		}
		progress = 0;
		setRunningState(true);
		world.playSound(null, pos, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.8f, 0.8f);
		markDirty();
		return true;
	}

	/** Takes a cup out. @return empty if there is none. */
	public ItemStack takeCup() {
		ItemStack cup = items.getStack(MachineKind.COFFEE_CUPS).split(1);
		if (!cup.isEmpty()) items.markDirty();
		return cup;
	}

	private void setCount(int slot, Item item, int count) {
		items.setStack(slot, count > 0 ? new ItemStack(item, count) : ItemStack.EMPTY);
	}

	/** A water bucket left in the GUI fills the tank as soon as there is room. */
	private void pourBucket() {
		if (items.getStack(MachineKind.COFFEE_WATER).isOf(Items.WATER_BUCKET) && fillWater()) {
			items.setStack(MachineKind.COFFEE_WATER, new ItemStack(Items.BUCKET));
			if (world != null) world.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 1.0f, 1.0f);
		}
	}

	/** Drops a cup in front of the machine (used by computers). */
	public boolean dispenseCup() {
		ItemStack cup = takeCup();
		if (cup.isEmpty() || world == null) return false;
		Direction f = getCachedState().get(CoffeeMakerBlock.FACING);
		ItemScatterer.spawn(world, pos.getX() + 0.5 + f.getOffsetX() * 0.8, pos.getY() + 0.3,
			pos.getZ() + 0.5 + f.getOffsetZ() * 0.8, cup);
		return true;
	}

	private void setRunningState(boolean running) {
		BlockState s = getCachedState();
		if (world != null && s.get(CoffeeMakerBlock.RUNNING) != running) {
			world.setBlockState(pos, s.with(CoffeeMakerBlock.RUNNING, running), 3);
		}
	}

	public void onRedstone(boolean powered) {
		if (powered && !wasPowered) start();
		wasPowered = powered;
	}

	public static void tick(World world, BlockPos pos, BlockState state, CoffeeMakerBlockEntity be) {
		if (world.isClient) return;
		be.pourBucket();
		if (!state.get(CoffeeMakerBlock.RUNNING)) return;
		be.progress++;
		if (be.progress % 20 == 0) {
			world.playSound(null, pos, SoundEvents.BLOCK_LAVA_AMBIENT, SoundCategory.BLOCKS, 0.4f, 1.6f);
		}
		if (be.progress >= BREW_TICKS) {
			// the beans can be taken out through the GUI while it brews
			if (be.water > 0 && be.getBeans() > 0) {
				be.water--;
				be.setCount(MachineKind.COFFEE_BEANS, Items.COCOA_BEANS, be.getBeans() - 1);
				be.setCount(MachineKind.COFFEE_CUPS, ModItems.COFFEE, Math.min(MAX_CUPS, be.getCups() + CUPS_PER_BREW));
				world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 1.0f, 1.2f);
			}
			be.progress = 0;
			be.setRunningState(false);
		}
		be.markDirty();
	}

	@Override
	public MachineKind kind() { return MachineKind.COFFEE_MAKER; }

	@Override
	public Inventory machineInventory() { return items; }

	@Override
	public Status status() {
		if (isBrewing()) return Status.RUNNING;
		if (water <= 0) return Status.NEED_WATER;
		if (getBeans() <= 0) return Status.NEED_BEANS;
		return getCups() + CUPS_PER_BREW > MAX_CUPS ? Status.CUPS_FULL : Status.READY;
	}

	@Override
	public Text getDisplayName() { return Text.translatable("container.cc_furniture.coffee_maker"); }

	@Override
	public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
		return new MachineScreenHandler(syncId, playerInventory, this);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putInt("Water", water);
		DefaultedList<ItemStack> list = DefaultedList.ofSize(items.size(), ItemStack.EMPTY);
		for (int i = 0; i < items.size(); i++) list.set(i, items.getStack(i));
		nbt.put("Slots", writeItems(new NbtCompound(), list));
		nbt.putInt("Progress", progress);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		water = nbt.getInt("Water");
		DefaultedList<ItemStack> list = DefaultedList.ofSize(items.size(), ItemStack.EMPTY);
		readItems(nbt.getCompound("Slots"), list);
		for (int i = 0; i < items.size(); i++) items.setStack(i, list.get(i));
		// worlds saved before the GUI stored plain numbers
		if (nbt.contains("Beans")) setCount(MachineKind.COFFEE_BEANS, Items.COCOA_BEANS, nbt.getInt("Beans"));
		if (nbt.contains("Cups")) setCount(MachineKind.COFFEE_CUPS, ModItems.COFFEE, nbt.getInt("Cups"));
		progress = nbt.getInt("Progress");
	}
}
