package com.ccfurniture.blockentity;

import com.ccfurniture.block.WaterPurifierBlock;
import com.ccfurniture.util.WaterContainer;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Filters unpurified water into purified water, 250 mL a second, and pours the purified water into the water
 * container directly below it (for example a water cooler). As a {@link WaterContainer} it takes water of
 * either kind in and gives purified water out.
 */
public class WaterPurifierBlockEntity extends ModBlockEntity implements WaterContainer {
	public static final int TANK_ML = 4000;
	public static final int STEP_ML = 250;

	private int dirty;
	private int clean;

	public WaterPurifierBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.WATER_PURIFIER, pos, state);
	}

	public int dirtyMl() { return dirty; }
	public int cleanMl() { return clean; }

	@Override
	public int waterMl() { return clean; }

	@Override
	public int capacityMl() { return TANK_ML; }

	@Override
	public boolean purified() { return true; }

	@Override
	public int roomMl(boolean purified) { return TANK_ML - (purified ? clean : dirty); }

	@Override
	public int addWater(int ml, boolean purified) {
		int accepted = Math.max(0, Math.min(roomMl(purified), ml));
		if (accepted == 0) return 0;
		if (purified) clean += accepted;
		else dirty += accepted;
		markDirty();
		return accepted;
	}

	@Override
	public int takeWater(int ml) {
		int taken = Math.min(ml, clean);
		clean -= taken;
		if (taken > 0) markDirty();
		return taken;
	}

	public static void tick(World world, BlockPos pos, BlockState state, WaterPurifierBlockEntity be) {
		if (world.getTime() % 20 != 0) return;
		boolean working = false;
		if (be.dirty > 0 && be.clean < TANK_ML) {
			int moved = Math.min(STEP_ML, Math.min(be.dirty, TANK_ML - be.clean));
			be.dirty -= moved;
			be.clean += moved;
			working = true;
			be.markDirty();
		}
		if (be.clean > 0 && world.getBlockEntity(pos.down()) instanceof WaterContainer below) {
			int moved = below.addWater(Math.min(STEP_ML, be.clean), true);
			if (moved > 0) {
				be.clean -= moved;
				be.markDirty();
			}
		}
		if (state.get(WaterPurifierBlock.ACTIVE) != working) {
			world.setBlockState(pos, state.with(WaterPurifierBlock.ACTIVE, working), 3);
		}
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putInt("Dirty", dirty);
		nbt.putInt("Clean", clean);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		dirty = Math.max(0, Math.min(TANK_ML, nbt.getInt("Dirty")));
		clean = Math.max(0, Math.min(TANK_ML, nbt.getInt("Clean")));
	}
}
