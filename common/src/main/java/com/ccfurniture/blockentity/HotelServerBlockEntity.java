package com.ccfurniture.blockentity;

import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.platform.Platform;
import com.ccfurniture.screen.HotelServerScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

/**
 * A hotel: its owner, price, earnings, the linked doors (which make up the rooms) and who has which room.
 * A stay lasts a number of nights of one Minecraft day (20 minutes of play) each.
 */
public class HotelServerBlockEntity extends ModBlockEntity {
	public static final int MAX_PRICE = 999, MAX_NIGHTS = 30, MAX_ROOM = 999;
	public static final long NIGHT = 24000L;

	/** @param stay written on the room cards; @param guest who rented it at a kiosk, or null */
	public record Booking(UUID stay, @Nullable UUID guest, long until) {}

	public enum BookResult { OK, NO_ROOM, TAKEN, NOT_ENOUGH }

	@Nullable
	private UUID owner;
	private ItemStack currency = new ItemStack(Items.EMERALD);
	private int price = 5;
	private int maxNights = 7;
	private int earnings;
	private boolean terminalOwnerOnly = true;
	private final Map<BlockPos, Integer> doors = new LinkedHashMap<>();
	private final Map<Integer, Booking> bookings = new TreeMap<>();

	public HotelServerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HOTEL_SERVER, pos, state);
	}

	// ---- ownership ----
	public void setOwner(UUID uuid) {
		owner = uuid;
		changed();
	}

	public boolean canManage(PlayerEntity player) {
		return owner != null && owner.equals(player.getUuid()) || player.isCreativeLevelTwoOp();
	}

	public boolean canBreak(PlayerEntity player) { return owner == null || canManage(player); }

	/** Who may work at a Check-in POS Terminal. */
	public boolean canUseTerminal(PlayerEntity player) { return !terminalOwnerOnly || canManage(player); }

	// ---- settings ----
	public ItemStack getCurrency() { return currency; }
	public int price() { return price; }
	public int maxNights() { return maxNights; }
	public int earnings() { return earnings; }
	public boolean terminalOwnerOnly() { return terminalOwnerOnly; }

	public void setCurrency(ItemStack stack) {
		currency = stack.copyWithCount(1);
		changed();
	}

	public void changePrice(int delta) {
		price = Math.max(0, Math.min(MAX_PRICE, price + delta));
		changed();
	}

	public void changeMaxNights(int delta) {
		maxNights = Math.max(1, Math.min(MAX_NIGHTS, maxNights + delta));
		changed();
	}

	public void toggleTerminalOwnerOnly() {
		terminalOwnerOnly = !terminalOwnerOnly;
		changed();
	}

	public void collectEarnings(PlayerEntity player) {
		for (ItemStack stack : earningsStacks()) player.getInventory().offerOrDrop(stack);
		earnings = 0;
		changed();
	}

	public List<ItemStack> earningsStacks() {
		List<ItemStack> out = new ArrayList<>();
		for (int left = earnings; left > 0; ) {
			int n = Math.min(left, currency.getMaxCount());
			out.add(new ItemStack(currency.getItem(), n));
			left -= n;
		}
		return out;
	}

	// ---- doors and rooms ----
	public void setDoor(BlockPos door, int room) {
		doors.put(door.toImmutable(), room);
		changed();
	}

	public void removeDoor(BlockPos door) {
		if (doors.remove(door) != null) changed();
	}

	/** The room numbers, in order. Doors that are gone are forgotten (when their chunk is loaded). */
	public List<Integer> rooms() {
		if (world != null && !world.isClient && doors.entrySet().removeIf(e -> world.isChunkLoaded(e.getKey())
			&& !(world.getBlockEntity(e.getKey()) instanceof HotelDoorBlockEntity d && d.isLinkedTo(pos)))) {
			markDirty();
		}
		return new ArrayList<>(new TreeSet<>(doors.values()));
	}

	/** A number for a newly linked door: one after the highest, starting at 101. */
	public int nextRoom() {
		int highest = 100;
		for (int room : doors.values()) highest = Math.max(highest, room);
		return Math.min(MAX_ROOM, highest + 1);
	}

	/** The current stay in a room, or null if it is free. */
	@Nullable
	public Booking booking(int room) {
		Booking b = bookings.get(room);
		if (b != null && world != null && !world.isClient && world.getTime() >= b.until()) {
			bookings.remove(room);
			markDirty();
			return null;
		}
		return b;
	}

	/** The room this player rented at a kiosk and still has, or 0. */
	public int roomOf(UUID guest) {
		for (int room : rooms()) {
			Booking b = booking(room);
			if (b != null && guest.equals(b.guest())) return room;
		}
		return 0;
	}

	/** Takes the price from the payer and books the room. */
	public BookResult book(PlayerEntity payer, int room, int nights, @Nullable UUID guest) {
		if (world == null || !rooms().contains(room)) return BookResult.NO_ROOM;
		if (booking(room) != null) return BookResult.TAKEN;
		nights = Math.max(1, Math.min(maxNights, nights));
		int total = price * nights;
		if (!take(payer, currency.getItem(), total)) return BookResult.NOT_ENOUGH;
		earnings += total;
		bookings.put(room, new Booking(UUID.randomUUID(), guest, world.getTime() + nights * NIGHT));
		changed();
		return BookResult.OK;
	}

	/** Ends a stay: its cards stop working. */
	public void checkOut(int room) {
		if (bookings.remove(room) != null) changed();
	}

	private static boolean take(PlayerEntity player, Item item, int amount) {
		PlayerInventory inv = player.getInventory();
		int have = 0;
		for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(item)) have += inv.getStack(i).getCount();
		if (have < amount) return false;
		int left = amount;
		for (int i = 0; i < inv.size() && left > 0; i++) {
			ItemStack s = inv.getStack(i);
			if (!s.isOf(item)) continue;
			int t = Math.min(left, s.getCount());
			s.decrement(t);
			left -= t;
		}
		inv.markDirty();
		return true;
	}

	public void openSettings(ServerPlayerEntity player) {
		HotelServerBlockEntity server = this;
		Platform.openMenu(player, new ModMenuFactory() {
			@Override
			public Text getDisplayName() { return Text.translatable("container.cc_furniture.hotel_server"); }

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return new HotelServerScreenHandler(syncId, inventory, server);
			}

			@Override
			public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {}
		});
	}

	// ---- saving and syncing ----
	private void changed() {
		markDirty();
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (owner != null) nbt.putUuid("Owner", owner);
		nbt.put("Currency", stackToNbt(currency));
		nbt.putInt("Price", price);
		nbt.putInt("MaxNights", maxNights);
		nbt.putInt("Earnings", earnings);
		nbt.putBoolean("TerminalOwnerOnly", terminalOwnerOnly);
		NbtList doorList = new NbtList();
		for (Map.Entry<BlockPos, Integer> e : doors.entrySet()) {
			NbtCompound d = new NbtCompound();
			d.putLong("Pos", e.getKey().asLong());
			d.putInt("Room", e.getValue());
			doorList.add(d);
		}
		nbt.put("Doors", doorList);
		NbtList stays = new NbtList();
		for (Map.Entry<Integer, Booking> e : bookings.entrySet()) {
			NbtCompound b = new NbtCompound();
			b.putInt("Room", e.getKey());
			b.putUuid("Stay", e.getValue().stay());
			if (e.getValue().guest() != null) b.putUuid("Guest", e.getValue().guest());
			b.putLong("Until", e.getValue().until());
			stays.add(b);
		}
		nbt.put("Bookings", stays);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
		// clients only get the owner
		if (!nbt.contains("Price")) return;
		ItemStack c = stackFromNbt(nbt.getCompound("Currency"));
		if (!c.isEmpty()) currency = c;
		price = nbt.getInt("Price");
		maxNights = Math.max(1, nbt.getInt("MaxNights"));
		earnings = nbt.getInt("Earnings");
		terminalOwnerOnly = nbt.getBoolean("TerminalOwnerOnly");
		doors.clear();
		for (NbtElement e : nbt.getList("Doors", NbtElement.COMPOUND_TYPE)) {
			NbtCompound d = (NbtCompound) e;
			doors.put(BlockPos.fromLong(d.getLong("Pos")), d.getInt("Room"));
		}
		bookings.clear();
		for (NbtElement e : nbt.getList("Bookings", NbtElement.COMPOUND_TYPE)) {
			NbtCompound b = (NbtCompound) e;
			bookings.put(b.getInt("Room"), new Booking(b.getUuid("Stay"), b.containsUuid("Guest") ? b.getUuid("Guest") : null,
				b.getLong("Until")));
		}
	}

	@Override
	protected NbtCompound initialData() {
		NbtCompound nbt = new NbtCompound();
		if (owner != null) nbt.putUuid("Owner", owner);
		return nbt;
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
