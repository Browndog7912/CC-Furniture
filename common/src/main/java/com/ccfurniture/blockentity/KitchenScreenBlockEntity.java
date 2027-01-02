package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * A kitchen order screen: linked to a restaurant server, it shows that restaurant's open orders and lets staff
 * work through them. It keeps a copy of the order counts (pushed by the server) for its display.
 */
public class KitchenScreenBlockEntity extends ModBlockEntity {
	@Nullable
	private BlockPos server;
	private int[] counts = new int[3];
	private int calls;

	public KitchenScreenBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.KITCHEN_SCREEN, pos, state);
	}

	public boolean isLinked() { return server != null; }
	public boolean isLinkedTo(BlockPos serverPos) { return server != null && server.equals(serverPos); }
	@Nullable
	public BlockPos getServerPos() { return server; }

	/** The restaurant server this screen belongs to, if it is loaded and still lists this screen. */
	@Nullable
	public RestaurantServerBlockEntity server() {
		if (server == null || world == null || !world.isChunkLoaded(server)) return null;
		if (world.getBlockEntity(server) instanceof RestaurantServerBlockEntity s && s.hasKitchen(pos)) return s;
		return null;
	}

	public void link(BlockPos serverPos) {
		server = serverPos.toImmutable();
		changed();
	}

	public void unlink() {
		server = null;
		counts = new int[3];
		calls = 0;
		changed();
	}

	public void sync(int[] newCounts, int newCalls) {
		if (Arrays.equals(counts, newCounts) && calls == newCalls) return;
		counts = Arrays.copyOf(newCounts, 3);
		calls = newCalls;
		changed();
	}

	public int count(int status) { return counts[Math.max(0, Math.min(2, status))]; }
	public int calls() { return calls; }

	private void changed() {
		markDirty();
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (server != null) nbt.putLong("Server", server.asLong());
		nbt.putIntArray("Counts", counts);
		nbt.putInt("Calls", calls);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		server = nbt.contains("Server") ? BlockPos.fromLong(nbt.getLong("Server")) : null;
		counts = Arrays.copyOf(nbt.getIntArray("Counts"), 3);
		calls = nbt.getInt("Calls");
	}

	@Override
	protected NbtCompound initialData() { return fullData(); }

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
