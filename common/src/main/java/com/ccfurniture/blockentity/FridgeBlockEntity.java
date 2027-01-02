package com.ccfurniture.blockentity;

import com.ccfurniture.block.FridgeBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.world.World;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** Fridge: a 27-slot container that a computer can lock so players can't open it. */
public class FridgeBlockEntity extends SimpleContainerBlockEntity {
	public static final int SIZE = 27;

	private boolean locked = false;

	public FridgeBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.FRIDGE, pos, state, SIZE);
	}

	/** Grows a fridge placed when it was one block tall, once there is air above it. */
	public static void tick(World world, BlockPos pos, BlockState state, FridgeBlockEntity fridge) {
		if (state.get(FridgeBlock.TALL) || world.getTime() % 20 != 0) return;
		BlockPos above = pos.up();
		if (above.getY() >= world.getTopY() || !world.getBlockState(above).isAir()) return;
		BlockState tall = state.with(FridgeBlock.TALL, true);
		world.setBlockState(above, tall.with(FridgeBlock.HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
		world.setBlockState(pos, tall, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
	}

	public boolean isLocked() { return locked; }

	public void setLocked(boolean locked) {
		this.locked = locked;
		markDirty();
	}

	@Override
	protected Text getContainerName() { return Text.translatable("container.cc_furniture.fridge"); }

	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) {
		return GenericContainerScreenHandler.createGeneric9x3(syncId, playerInventory, this);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putBoolean("Locked", locked);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		locked = nbt.getBoolean("Locked");
	}
}
