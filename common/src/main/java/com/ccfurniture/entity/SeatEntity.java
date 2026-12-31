package com.ccfurniture.entity;

import com.ccfurniture.block.ArmchairBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;

/** Invisible thing a player rides while sitting. Removes itself when empty or when the chair is gone. */
public class SeatEntity extends Entity {
	public SeatEntity(EntityType<?> type, World world) {
		super(type, world);
		this.noClip = true;
	}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient
			&& (!hasPassengers() || !(getWorld().getBlockState(getBlockPos()).getBlock() instanceof ArmchairBlock))) {
			discard();
		}
	}

	@Override
	protected void initDataTracker() {}

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
