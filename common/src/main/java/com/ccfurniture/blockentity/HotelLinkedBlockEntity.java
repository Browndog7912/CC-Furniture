package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

/** Something paired with a Hotel Server by the Link Tool. */
public abstract class HotelLinkedBlockEntity extends ModBlockEntity {
	@Nullable
	private BlockPos server;

	protected HotelLinkedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public boolean isLinked() { return server != null; }
	public boolean isLinkedTo(BlockPos serverPos) { return server != null && server.equals(serverPos); }
	@Nullable
	public BlockPos serverPos() { return server; }

	/** The hotel this belongs to, if it is loaded. */
	@Nullable
	public HotelServerBlockEntity server() {
		if (server == null || world == null || !world.isChunkLoaded(server)) return null;
		return world.getBlockEntity(server) instanceof HotelServerBlockEntity s ? s : null;
	}

	public void link(@Nullable BlockPos serverPos) {
		server = serverPos == null ? null : serverPos.toImmutable();
		changed();
	}

	protected void changed() {
		markDirty();
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (server != null) nbt.putLong("Server", server.asLong());
		// never empty, so that an unlink reaches clients too
		nbt.putBoolean("Linked", server != null);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		server = nbt.contains("Server") ? BlockPos.fromLong(nbt.getLong("Server")) : null;
	}

	@Override
	protected NbtCompound initialData() { return fullData(); }

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
