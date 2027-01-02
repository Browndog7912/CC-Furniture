package com.ccfurniture.blockentity;

import com.ccfurniture.block.ClimateUnitBlock;
import com.ccfurniture.climate.Climate;
import com.ccfurniture.climate.ClimateZones;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Air conditioner or heater: its target temperature and the thermostat it is linked to, if any. */
public class ClimateUnitBlockEntity extends ModBlockEntity {
	@Nullable
	private BlockPos thermostat;
	private int target;

	public ClimateUnitBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.CLIMATE_UNIT, pos, state);
		target = isHeater() ? Climate.DEFAULT_HEAT : Climate.DEFAULT_COOL;
	}

	public boolean isHeater() {
		return getCachedState().getBlock() instanceof ClimateUnitBlock unit && unit.isHeater();
	}

	public boolean isOn() { return getCachedState().get(ClimateUnitBlock.ON); }

	public int getTarget() { return target; }

	@Nullable
	public BlockPos getThermostat() { return thermostat; }

	public void setThermostat(@Nullable BlockPos pos) {
		thermostat = pos == null ? null : pos.toImmutable();
		if (thermostat == null) apply(false, isHeater() ? Climate.DEFAULT_HEAT : Climate.DEFAULT_COOL);
		markDirty();
	}

	/** Switches the unit and sets its temperature (server side). */
	public void apply(boolean on, int celsius) {
		if (target != celsius) {
			target = celsius;
			markDirty();
		}
		if (world == null || isRemoved()) return;
		BlockState state = world.getBlockState(pos);
		if (state.getBlock() instanceof ClimateUnitBlock && state.get(ClimateUnitBlock.ON) != on) {
			world.setBlockState(pos, state.with(ClimateUnitBlock.ON, on), 3);
		}
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, ClimateUnitBlockEntity be) {
		long time = world.getTime();
		// the thermostat was broken or no longer lists this unit
		if (be.thermostat != null && time % 20 == 0 && world.isChunkLoaded(be.thermostat)
			&& !(world.getBlockEntity(be.thermostat) instanceof ThermostatBlockEntity t && t.controls(pos))) {
			be.setThermostat(null);
			return;
		}
		if (!state.get(ClimateUnitBlock.ON)) return;
		if (time % ClimateZones.PERIOD == 0 && world instanceof ServerWorld server) {
			for (ServerPlayerEntity player : server.getPlayers()) {
				BlockPos at = player.getBlockPos();
				if (Math.abs(at.getX() - pos.getX()) <= Climate.RANGE && Math.abs(at.getZ() - pos.getZ()) <= Climate.RANGE
					&& Math.abs(at.getY() - pos.getY()) <= Climate.RANGE_VERTICAL) {
					ClimateZones.mark(player.getUuid(), time, be.isHeater(), be.target);
				}
			}
		}
		if (time % 40 == 0) {
			if (be.isHeater()) {
				world.playSound(null, pos, SoundEvents.BLOCK_CAMPFIRE_CRACKLE, SoundCategory.BLOCKS, 0.5f, 0.8f);
			} else {
				world.playSound(null, pos, SoundEvents.BLOCK_BEACON_AMBIENT, SoundCategory.BLOCKS, 0.25f, 1.8f);
			}
		}
	}

	/** Cold air from the air conditioner's louvre; rising embers and smoke from the heater. */
	public static void clientTick(World world, BlockPos pos, BlockState state, ClimateUnitBlockEntity be) {
		if (!state.get(ClimateUnitBlock.ON) || world.getTime() % 4 != 0) return;
		Direction f = state.get(ClimateUnitBlock.FACING);
		Direction side = f.rotateYClockwise();
		double across = (world.random.nextDouble() - 0.5) * 0.75;
		boolean heater = be.isHeater();
		double out = heater ? -0.15 : -0.02;   // distance from the block centre towards the front
		double x = pos.getX() + 0.5 + f.getOffsetX() * out + side.getOffsetX() * across;
		double z = pos.getZ() + 0.5 + f.getOffsetZ() * out + side.getOffsetZ() * across;
		if (heater) {
			world.addParticle(world.random.nextInt(3) == 0 ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME,
				x, pos.getY() + 0.7, z, f.getOffsetX() * 0.005, 0.012, f.getOffsetZ() * 0.005);
		} else {
			world.addParticle(world.random.nextInt(3) == 0 ? ParticleTypes.CLOUD : ParticleTypes.SNOWFLAKE,
				x, pos.getY() + 0.4, z, f.getOffsetX() * 0.05, -0.02, f.getOffsetZ() * 0.05);
		}
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putInt("Target", target);
		if (thermostat != null) nbt.putLong("Thermostat", thermostat.asLong());
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		if (nbt.contains("Target")) target = nbt.getInt("Target");
		thermostat = nbt.contains("Thermostat") ? BlockPos.fromLong(nbt.getLong("Thermostat")) : null;
	}
}
