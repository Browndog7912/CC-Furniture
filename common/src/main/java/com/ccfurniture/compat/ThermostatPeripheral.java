package com.ccfurniture.compat;

import com.ccfurniture.blockentity.ClimateUnitBlockEntity;
import com.ccfurniture.blockentity.ThermostatBlockEntity;
import com.ccfurniture.climate.Climate;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Peripheral type "thermostat". Temperatures are in Celsius. */
public class ThermostatPeripheral implements IPeripheral {
	private final ThermostatBlockEntity be;

	public ThermostatPeripheral(ThermostatBlockEntity be) { this.be = be; }

	@Override
	public String getType() { return "thermostat"; }

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof ThermostatPeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }

	@LuaFunction(mainThread = true)
	public final int getTemperature() { return be.getRoomCelsius(); }

	@LuaFunction(mainThread = true)
	public final int getTargetTemperature() { return be.getTarget(); }

	/** Sets the temperature of every linked air conditioner and heater. */
	@LuaFunction(mainThread = true)
	public final void setTargetTemperature(int celsius) throws LuaException {
		if (celsius < Climate.MIN_TARGET || celsius > Climate.MAX_TARGET) {
			throw new LuaException("Temperature out of range (" + Climate.MIN_TARGET + "-" + Climate.MAX_TARGET + ")");
		}
		be.setTarget(celsius);
	}

	/** "off", "cool", "heat" or "auto". */
	@LuaFunction(mainThread = true)
	public final String getMode() { return be.getMode().id(); }

	@LuaFunction(mainThread = true)
	public final void setMode(String mode) throws LuaException {
		for (Climate.Mode m : Climate.Mode.values()) {
			if (m.id().equals(mode.toLowerCase(Locale.ROOT))) {
				be.setMode(m);
				return;
			}
		}
		throw new LuaException("Mode must be off, cool, heat or auto");
	}

	/** number -> {type, on, target, x, y, z}; x/y/z are offsets from the thermostat. */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getUnits() {
		Map<Integer, Object> out = new HashMap<>();
		List<BlockPos> units = be.getUnits();
		for (int i = 0; i < units.size(); i++) {
			BlockPos p = units.get(i);
			Map<String, Object> info = new HashMap<>();
			info.put("x", p.getX() - be.getPos().getX());
			info.put("y", p.getY() - be.getPos().getY());
			info.put("z", p.getZ() - be.getPos().getZ());
			if (be.getWorld() != null && be.getWorld().isChunkLoaded(p)
				&& be.getWorld().getBlockEntity(p) instanceof ClimateUnitBlockEntity unit) {
				info.put("type", unit.isHeater() ? "heater" : "air_conditioner");
				info.put("on", unit.isOn());
				info.put("target", unit.getTarget());
			}
			out.put(i + 1, info);
		}
		return out;
	}
}
