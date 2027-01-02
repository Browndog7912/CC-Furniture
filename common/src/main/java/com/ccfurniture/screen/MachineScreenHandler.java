package com.ccfurniture.screen;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import org.jetbrains.annotations.Nullable;

/** Shared GUI for the machines with a Start button (button id 0). */
public class MachineScreenHandler extends ScreenHandler {
	public static final int START = 0;

	public final MachineKind kind;
	@Nullable
	private final Machine machine;
	/** progress, water, status */
	private final PropertyDelegate values;

	/** Client side. */
	public MachineScreenHandler(int syncId, PlayerInventory playerInventory, PacketByteBuf buf) {
		this(syncId, playerInventory, buf.readEnumConstant(MachineKind.class), null);
	}

	/** Server side. */
	public MachineScreenHandler(int syncId, PlayerInventory playerInventory, Machine machine) {
		this(syncId, playerInventory, machine.kind(), machine);
	}

	private MachineScreenHandler(int syncId, PlayerInventory playerInventory, MachineKind kind, @Nullable Machine machine) {
		super(ModScreenHandlers.MACHINE, syncId);
		this.kind = kind;
		this.machine = machine;
		this.values = machine == null ? new ArrayPropertyDelegate(3) : new PropertyDelegate() {
			@Override
			public int get(int i) {
				return switch (i) {
					case 0 -> machine.getProgress();
					case 1 -> machine.getWater();
					default -> machine.status().ordinal();
				};
			}

			@Override
			public void set(int i, int value) {}

			@Override
			public int size() { return 3; }
		};

		Inventory inventory = machine == null ? new SimpleInventory(kind.slots.length) : machine.machineInventory();
		for (int i = 0; i < kind.slots.length; i++) {
			int slotNumber = i;
			addSlot(new Slot(inventory, i, kind.slots[i][0], kind.slots[i][1]) {
				@Override
				public boolean canInsert(ItemStack stack) {
					// no topping up a toaster or blender mid-cycle
					boolean locked = (kind == MachineKind.TOASTER || kind == MachineKind.BLENDER || kind == MachineKind.WAFFLE_MAKER)
						&& getStatus() == Machine.Status.RUNNING;
					return !locked && kind.accepts(slotNumber, stack);
				}

				@Override
				public int getMaxItemCount() { return kind.maxCount(slotNumber); }
			});
		}
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
		}
		for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c, 8 + c * 18, 142));
		addProperties(values);
	}

	public int getProgress() { return values.get(0); }

	public int getWater() { return values.get(1); }

	public Machine.Status getStatus() {
		Machine.Status[] all = Machine.Status.values();
		return all[Math.max(0, Math.min(all.length - 1, values.get(2)))];
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (id != START || machine == null || !canUse(player)) return false;
		machine.start();
		sendContentUpdates();
		return true;
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int slotIndex) {
		Slot slot = slots.get(slotIndex);
		if (slot == null || !slot.hasStack()) return ItemStack.EMPTY;
		ItemStack original = slot.getStack();
		ItemStack result = original.copy();
		int size = kind.slots.length;
		if (slotIndex < size) {
			if (!insertItem(original, size, slots.size(), true)) return ItemStack.EMPTY;
		} else {
			// not insertItem: when merging it ignores a slot's own stack limit
			for (int pass = 0; pass < 2; pass++) {
				for (int i = 0; i < size && !original.isEmpty(); i++) {
					Slot target = slots.get(i);
					if (target.hasStack() == (pass == 0)) target.insertStack(original, original.getCount());
				}
			}
			if (original.getCount() == result.getCount()) return ItemStack.EMPTY;
		}
		if (original.isEmpty()) slot.setStack(ItemStack.EMPTY);
		else slot.markDirty();
		return result;
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		if (!(machine instanceof BlockEntity be)) return machine == null;
		return !be.isRemoved() && be.getWorld() != null && be.getWorld().getBlockEntity(be.getPos()) == be
			&& player.squaredDistanceTo(be.getPos().toCenterPos()) <= 64.0;
	}
}
