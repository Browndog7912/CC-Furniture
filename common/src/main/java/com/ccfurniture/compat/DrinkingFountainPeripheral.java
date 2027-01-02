package com.ccfurniture.compat;

import com.ccfurniture.blockentity.DrinkingFountainBlockEntity;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import org.jetbrains.annotations.Nullable;

/** Peripheral type "drinking_fountain". */
public class DrinkingFountainPeripheral implements IPeripheral {
	private final DrinkingFountainBlockEntity be;

	public DrinkingFountainPeripheral(DrinkingFountainBlockEntity be) { this.be = be; }

	@Override
	public String getType() { return "drinking_fountain"; }

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof DrinkingFountainPeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }

	@LuaFunction(mainThread = true)
	public final boolean isEnabled() { return be.isEnabled(); }

	@LuaFunction(mainThread = true)
	public final void setEnabled(boolean enabled) { be.setEnabled(enabled); }

	/** Millilitres used since the last reset. */
	@LuaFunction(mainThread = true)
	public final long getWaterUsed() { return be.getWaterUsed(); }

	@LuaFunction(mainThread = true)
	public final void resetWaterUsed() { be.resetWaterUsed(); }
}
