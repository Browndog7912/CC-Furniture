package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.Generic3x3ContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public class ToolboxBlockEntity extends SimpleContainerBlockEntity {
	public ToolboxBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.TOOLBOX, pos, state, 9);
	}

	/** Used by hoppers. */
	@Override
	public boolean isValid(int slot, ItemStack stack) { return stack.getItem().canBeNested(); }

	@Override
	protected Text getContainerName() { return Text.translatable("container.cc_furniture.toolbox"); }

	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
		Generic3x3ContainerScreenHandler handler = new Generic3x3ContainerScreenHandler(syncId, playerInventory, this);
		// swap in slots that refuse toolboxes and shulker boxes, so contents can't be nested
		for (int i = 0; i < size(); i++) {
			Slot old = handler.slots.get(i);
			Slot slot = new Slot(this, old.getIndex(), old.x, old.y) {
				@Override
				public boolean canInsert(ItemStack stack) { return stack.getItem().canBeNested(); }
			};
			slot.id = old.id;
			handler.slots.set(i, slot);
		}
		return handler;
	}
}
