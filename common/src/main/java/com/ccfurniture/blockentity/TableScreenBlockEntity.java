package com.ccfurniture.blockentity;

import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.screen.TableOrderScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

/** A table's screen: linked to a restaurant server, which gives it a table number and a menu. */
public class TableScreenBlockEntity extends ModBlockEntity implements ModMenuFactory {
	public static final int NONE = 0, WAITING = 1, COOKING = 2, READY = 3;

	@Nullable
	private BlockPos server;
	private int number;
	private int status;

	public TableScreenBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.TABLE_SCREEN, pos, state);
	}

	protected TableScreenBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** Whether the server still knows this screen. */
	protected boolean listedBy(RestaurantServerBlockEntity s) { return s.tableNumber(pos) == number; }

	public boolean isLinked() { return server != null; }
	public int getNumber() { return number; }
	public int getStatus() { return status; }
	@Nullable
	public BlockPos getServerPos() { return server; }

	public boolean isLinkedTo(BlockPos pos) { return server != null && server.equals(pos); }

	/** The restaurant this table belongs to, if it is loaded and still lists this table. */
	@Nullable
	public RestaurantServerBlockEntity server() {
		if (server == null || world == null || !world.isChunkLoaded(server)) return null;
		if (world.getBlockEntity(server) instanceof RestaurantServerBlockEntity s && listedBy(s)) return s;
		return null;
	}

	public void link(BlockPos serverPos, int tableNumber) {
		server = serverPos.toImmutable();
		number = tableNumber;
		status = NONE;
		changed();
	}

	public void unlink() {
		server = null;
		number = 0;
		status = NONE;
		changed();
	}

	public void setStatus(int value) {
		if (status == value) return;
		status = value;
		changed();
	}

	private void changed() {
		markDirty();
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	public Text getDisplayName() { return Text.translatable("container.cc_furniture.table_screen"); }

	@Override
	public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity player) {
		return new TableOrderScreenHandler(syncId, inventory, this);
	}

	@Override
	public void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf) { buf.writeByte(screenMode()); }

	/** A TableOrderScreenHandler MODE constant. */
	public int screenMode() { return TableOrderScreenHandler.MODE_TABLE; }

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (server != null) nbt.putLong("Server", server.asLong());
		nbt.putInt("Number", number);
		nbt.putInt("Status", status);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		server = nbt.contains("Server") ? BlockPos.fromLong(nbt.getLong("Server")) : null;
		number = nbt.getInt("Number");
		status = nbt.getInt("Status");
	}

	@Override
	protected NbtCompound initialData() { return fullData(); }

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
