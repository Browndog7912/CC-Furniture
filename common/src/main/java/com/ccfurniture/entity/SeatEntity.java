package com.ccfurniture.entity;

import com.ccfurniture.block.ArmchairBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
//#if MC >= 12100
import net.minecraft.entity.data.DataTracker;
//#endif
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

//#if MC >= 12100
	@Override
	protected void initDataTracker(DataTracker.Builder builder) {}
//#else
	@Override
	protected void initDataTracker() {}
//#endif

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {}
}
