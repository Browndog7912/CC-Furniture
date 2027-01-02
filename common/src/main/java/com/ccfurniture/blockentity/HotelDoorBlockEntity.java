package com.ccfurniture.blockentity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** A hotel door's room number and owner (kept in its lower half). */
public class HotelDoorBlockEntity extends HotelLinkedBlockEntity {
	@Nullable
	private UUID owner;
	private int room;

	public HotelDoorBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HOTEL_DOOR, pos, state);
	}

	/** 0 until the door has been given a number. */
	public int room() { return room; }

	public void setOwner(UUID uuid) {
		owner = uuid;
		changed();
	}

	/** The hotel's owner; while there is no hotel to ask, whoever placed the door. */
	public boolean canManage(PlayerEntity player) {
		HotelServerBlockEntity hotel = server();
		if (hotel != null) return hotel.canManage(player);
		return player.isCreativeLevelTwoOp() || owner != null && owner.equals(player.getUuid());
	}

	public void setRoom(int number) {
		room = Math.max(1, Math.min(HotelServerBlockEntity.MAX_ROOM, number));
		changed();
		HotelServerBlockEntity hotel = server();
		if (hotel != null) hotel.setDoor(pos, room);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (owner != null) nbt.putUuid("Owner", owner);
		nbt.putInt("Room", room);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
		room = nbt.getInt("Room");
	}
}
