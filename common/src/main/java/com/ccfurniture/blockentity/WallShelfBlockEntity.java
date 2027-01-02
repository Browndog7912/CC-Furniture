package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** Three single-item spots. Contents are synced to clients so they can be drawn. */
public class WallShelfBlockEntity extends SimpleContainerBlockEntity {
	public WallShelfBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.WALL_SHELF, pos, state, 3);
	}

	@Override
	public int getMaxCountPerStack() { return 1; }

	@Override
	public void markDirty() {
		super.markDirty();
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }

	@Override
	protected NbtCompound initialData() { return fullData(); }

	@Override
	protected Text getContainerName() { return Text.translatable("block.cc_furniture.wall_shelf"); }

	/** The shelf has no screen; items are placed and taken by hand. */
	@Override
	protected ScreenHandler createScreenHandler(int syncId, PlayerInventory playerInventory) { return null; }
}
