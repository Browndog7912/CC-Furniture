package com.ccfurniture.screen;

import com.ccfurniture.blockentity.HotelDoorBlockEntity;
import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.platform.Platform;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;

/** The Wrench's screen: a door's room number. Button ids index STEPS. */
public class RoomNumberScreenHandler extends ScreenHandler {
	public static final int[] STEPS = {-100, -10, -1, 1, 10, 100};

	private final PropertyDelegate data = new ArrayPropertyDelegate(1);
	@Nullable
	private final HotelDoorBlockEntity door;

	/** Client side. */
	public RoomNumberScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, (HotelDoorBlockEntity) null);
	}

	private RoomNumberScreenHandler(int syncId, @Nullable HotelDoorBlockEntity door) {
		super(ModScreenHandlers.ROOM_NUMBER, syncId);
		this.door = door;
		addProperties(data);
		if (door != null) data.set(0, door.room());
	}

	public static void open(ServerPlayerEntity player, HotelDoorBlockEntity door) {
		Platform.openMenu(player, new ModMenuFactory() {
			@Override
			public Text getDisplayName() { return Text.translatable("container.cc_furniture.room_number"); }

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return new RoomNumberScreenHandler(syncId, door);
			}

			@Override
			public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {}
		});
	}

	public int room() { return data.get(0); }

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (door == null || id < 0 || id >= STEPS.length || !door.canManage(player)) return false;
		door.setRoom(door.room() + STEPS[id]);
		data.set(0, door.room());
		sendContentUpdates();
		return true;
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int slot) { return ItemStack.EMPTY; }

	@Override
	public boolean canUse(PlayerEntity player) {
		return door == null || (!door.isRemoved() && door.canManage(player) && player.squaredDistanceTo(
			door.getPos().getX() + 0.5, door.getPos().getY() + 0.5, door.getPos().getZ() + 0.5) <= 64.0);
	}
}
