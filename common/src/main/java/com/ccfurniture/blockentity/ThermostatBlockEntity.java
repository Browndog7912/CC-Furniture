package com.ccfurniture.blockentity;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.climate.Climate;
import com.ccfurniture.climate.ClimateCompat;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Controls the linked units (up to the configured maximum, 8 by default). The shown room temperature moves 1 degree a second towards the target while a
 * matching unit runs, and back towards the outside temperature otherwise.
 */
public class ThermostatBlockEntity extends ModBlockEntity {
	private final List<BlockPos> units = new ArrayList<>();
	private int target = 21;
	private Climate.Mode mode = Climate.Mode.OFF;
	private int room = 21;
	/** False until the first reading, so a new thermostat starts at the outside temperature. */
	private boolean measured;

	public ThermostatBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.THERMOSTAT, pos, state);
	}

	public int getTarget() { return target; }
	public Climate.Mode getMode() { return mode; }
	public int getRoomCelsius() { return room; }
	public int getUnitCount() { return units.size(); }
	public List<BlockPos> getUnits() { return List.copyOf(units); }
	public boolean controls(BlockPos pos) { return units.contains(pos); }

	/** Opens the thermostat GUI for a player (server side). */
	public void openGui(PlayerEntity player) {
		ThermostatBlockEntity thermostat = this;
		Platform.openMenu(player, new ModMenuFactory() {
			@Override
			public Text getDisplayName() { return Text.translatable("container.cc_furniture.thermostat"); }

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return new com.ccfurniture.screen.ThermostatScreenHandler(syncId, inventory, thermostat);
			}

			@Override
			public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {}
		});
	}

	public void setTarget(int celsius) {
		target = Climate.clampTarget(celsius);
		changed();
	}

	public void setMode(Climate.Mode next) {
		mode = next;
		changed();
	}

	/** @return "linked", "too_far" or "too_many" (message key suffixes). */
	public String addUnit(ClimateUnitBlockEntity unit) {
		if (world == null || !unit.getPos().isWithinDistance(pos, CCFurnitureConfig.thermostatMaxDistance)) return "too_far";
		if (units.size() >= CCFurnitureConfig.thermostatMaxUnits) return "too_many";
		BlockPos old = unit.getThermostat();
		if (old != null && world.getBlockEntity(old) instanceof ThermostatBlockEntity other && other != this) {
			other.removeUnit(unit.getPos());
		}
		if (!units.contains(unit.getPos())) units.add(unit.getPos().toImmutable());
		unit.setThermostat(pos);
		changed();
		return "linked";
	}

	public void removeUnit(BlockPos unitPos) {
		if (!units.remove(unitPos)) return;
		if (world != null && world.getBlockEntity(unitPos) instanceof ClimateUnitBlockEntity unit) {
			unit.setThermostat(null);
		}
		changed();
	}

	private void changed() {
		if (world != null && !world.isClient) drive(ClimateCompat.ambientCelsius(world, pos));
		markDirty();
		sync();
	}

	/** Whether a unit of this kind should run now. */
	private boolean wants(boolean heater, int outside) {
		return switch (mode) {
			case OFF -> false;
			case COOL -> !heater;
			case HEAT -> heater;
			case AUTO -> heater ? outside < target : outside > target;
		};
	}

	/** Pushes mode and target to every loaded unit and forgets units that are gone. Returns what is running. */
	private boolean[] drive(int outside) {
		boolean[] running = {false, false};   // cooling, heating
		if (world == null || world.isClient) return running;
		units.removeIf(p -> world.isChunkLoaded(p)
			&& !(world.getBlockEntity(p) instanceof ClimateUnitBlockEntity u && pos.equals(u.getThermostat())));
		for (BlockPos p : units) {
			if (world.isChunkLoaded(p) && world.getBlockEntity(p) instanceof ClimateUnitBlockEntity unit) {
				boolean on = wants(unit.isHeater(), outside);
				unit.apply(on, target);
				if (on) running[unit.isHeater() ? 1 : 0] = true;
			}
		}
		return running;
	}

	public static void tick(World world, BlockPos pos, BlockState state, ThermostatBlockEntity be) {
		if (world.getTime() % 20 != 0) return;
		int count = be.units.size();
		int outside = ClimateCompat.ambientCelsius(world, pos);
		boolean[] running = be.drive(outside);
		int goal = outside;
		if (running[0] && goal > be.target) goal = be.target;
		if (running[1] && goal < be.target) goal = be.target;
		int next = be.measured ? be.room + Integer.signum(goal - be.room) : outside;
		if (next != be.room || !be.measured || count != be.units.size()) {
			be.room = next;
			be.measured = true;
			be.markDirty();
			be.sync();
		}
	}

	private void sync() {
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putInt("Target", target);
		nbt.putInt("Mode", mode.ordinal());
		nbt.putInt("Room", room);
		nbt.putBoolean("Measured", measured);
		nbt.putLongArray("Units", units.stream().mapToLong(BlockPos::asLong).toArray());
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		if (nbt.contains("Target")) target = nbt.getInt("Target");
		mode = Climate.Mode.values()[Math.floorMod(nbt.getInt("Mode"), Climate.Mode.values().length)];
		if (nbt.contains("Room")) room = nbt.getInt("Room");
		measured = nbt.getBoolean("Measured");
		units.clear();
		for (long packed : nbt.getLongArray("Units")) units.add(BlockPos.fromLong(packed));
	}

	/** The client draws the screen, so it needs the numbers. */
	@Override
	protected NbtCompound initialData() { return fullData(); }

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}
}
