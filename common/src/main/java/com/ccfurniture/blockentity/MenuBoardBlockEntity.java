package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One block of a menu board. A linked board keeps a copy of its restaurant's menu, refreshed every second while the
 * server is loaded, so the board still shows it when the server is not.
 */
public class MenuBoardBlockEntity extends ModBlockEntity {
	public record Dish(ItemStack stack, int price, int category) {}

	@Nullable
	private BlockPos server;
	/** The menu as saved and sent to clients. */
	private NbtCompound menu = new NbtCompound();
	private List<Dish> dishes = new ArrayList<>();
	private ItemStack currency = ItemStack.EMPTY;

	// how this block is drawn; worked out and used by the client's renderer only
	public long layoutTime = Long.MIN_VALUE;
	public int layoutWidth, layoutHeight;
	@Nullable
	public MenuBoardBlockEntity layoutSource;

	public MenuBoardBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.MENU_BOARD, pos, state);
	}

	public boolean isLinked() { return server != null; }
	public boolean isLinkedTo(BlockPos serverPos) { return server != null && server.equals(serverPos); }
	public List<Dish> dishes() { return dishes; }
	public ItemStack currency() { return currency; }

	public void link(BlockPos serverPos) {
		server = serverPos.toImmutable();
		refresh();
		changed();
	}

	public void unlink() {
		server = null;
		menu = new NbtCompound();
		dishes = new ArrayList<>();
		currency = ItemStack.EMPTY;
		changed();
	}

	public static void tick(World world, BlockPos pos, BlockState state, MenuBoardBlockEntity board) {
		if (board.server != null && world.getTime() % 20 == 0) board.refresh();
	}

	/** Copies the menu from the server, and tells clients if it changed. Unlinks if the server is gone. */
	private void refresh() {
		if (world == null || server == null || !world.isChunkLoaded(server)) return;
		if (!(world.getBlockEntity(server) instanceof RestaurantServerBlockEntity s)) {
			unlink();
			return;
		}
		NbtList list = new NbtList();
		for (int i = 0; i < RestaurantServerBlockEntity.MENU; i++) {
			if (!s.available(i)) continue;
			NbtCompound entry = new NbtCompound();
			entry.put("Dish", stackToNbt(s.dish(i)));
			entry.putInt("Price", s.price(i));
			entry.putInt("Category", s.category(i));
			list.add(entry);
		}
		NbtCompound now = new NbtCompound();
		now.put("Dishes", list);
		now.put("Currency", stackToNbt(s.getCurrency()));
		if (now.equals(menu)) return;
		decode(now);
		changed();
	}

	private void decode(NbtCompound nbt) {
		menu = nbt;
		List<Dish> list = new ArrayList<>();
		for (NbtElement e : nbt.getList("Dishes", NbtElement.COMPOUND_TYPE)) {
			NbtCompound entry = (NbtCompound) e;
			list.add(new Dish(stackFromNbt(entry.getCompound("Dish")), entry.getInt("Price"), entry.getInt("Category")));
		}
		dishes = list;
		currency = nbt.contains("Currency") ? stackFromNbt(nbt.getCompound("Currency")) : ItemStack.EMPTY;
	}

	private void changed() {
		markDirty();
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (server != null) nbt.putLong("Server", server.asLong());
		nbt.put("Menu", menu);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		server = nbt.contains("Server") ? BlockPos.fromLong(nbt.getLong("Server")) : null;
		decode(nbt.getCompound("Menu"));
		layoutTime = Long.MIN_VALUE;
	}

	@Override
	protected NbtCompound initialData() { return fullData(); }

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
