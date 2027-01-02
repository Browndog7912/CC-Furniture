package com.ccfurniture.compat;

import com.ccfurniture.block.CeilingFanBlock;
import com.ccfurniture.blockentity.CeilingFanBlockEntity;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.block.BlockState;
import org.jetbrains.annotations.Nullable;

/** Peripheral type "ceiling_fan". */
public class CeilingFanPeripheral implements IPeripheral {
	private final CeilingFanBlockEntity be;

	public CeilingFanPeripheral(CeilingFanBlockEntity be) { this.be = be; }

	@Override
	public String getType() { return "ceiling_fan"; }

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof CeilingFanPeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }

	private BlockState state() { return be.getCachedState(); }

	private void apply(BlockState next) {
		if (be.getWorld() != null && !be.isRemoved() && next != state()) {
			be.getWorld().setBlockState(be.getPos(), next, 3);
		}
	}

	/** 0 (off) to 3. */
	@LuaFunction(mainThread = true)
	public final int getSpeed() { return state().get(CeilingFanBlock.SPEED); }

	@LuaFunction(mainThread = true)
	public final void setSpeed(int speed) throws LuaException {
		if (speed < 0 || speed > CeilingFanBlock.MAX_SPEED) {
			throw new LuaException("Speed out of range (0-" + CeilingFanBlock.MAX_SPEED + ")");
		}
		apply(state().with(CeilingFanBlock.SPEED, speed));
	}

	@LuaFunction(mainThread = true)
	public final boolean isOn() { return getSpeed() > 0; }

	/** on: starts at speed 2 unless already running. off: speed 0. */
	@LuaFunction(mainThread = true)
	public final void setOn(boolean on) {
		int speed = !on ? 0 : isOn() ? getSpeed() : CeilingFanBlock.DEFAULT_SPEED;
		apply(state().with(CeilingFanBlock.SPEED, speed));
	}

	/** Returns whether the fan is on afterwards. */
	@LuaFunction(mainThread = true)
	public final boolean toggle() {
		setOn(!isOn());
		return isOn();
	}

	@LuaFunction(mainThread = true)
	public final boolean isLightOn() { return state().get(CeilingFanBlock.LIT); }

	@LuaFunction(mainThread = true)
	public final void setLight(boolean on) { apply(state().with(CeilingFanBlock.LIT, on)); }

	/** Returns whether the light is on afterwards. */
	@LuaFunction(mainThread = true)
	public final boolean toggleLight() {
		setLight(!isLightOn());
		return isLightOn();
	}

	@LuaFunction(mainThread = true)
	public final boolean isReversed() { return state().get(CeilingFanBlock.REVERSED); }

	@LuaFunction(mainThread = true)
	public final void setReversed(boolean reversed) { apply(state().with(CeilingFanBlock.REVERSED, reversed)); }
}
