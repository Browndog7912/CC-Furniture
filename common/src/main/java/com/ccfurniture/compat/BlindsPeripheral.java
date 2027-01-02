package com.ccfurniture.compat;

import com.ccfurniture.block.BlindsBlock;
import com.ccfurniture.blockentity.BlindsBlockEntity;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.block.BlockState;
import org.jetbrains.annotations.Nullable;

/** Peripheral type "blinds". */
public class BlindsPeripheral implements IPeripheral {
	private final BlindsBlockEntity be;

	public BlindsPeripheral(BlindsBlockEntity be) { this.be = be; }

	@Override
	public String getType() { return "blinds"; }

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof BlindsPeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }

	@LuaFunction(mainThread = true)
	public final boolean isOpen() { return be.getCachedState().get(BlindsBlock.OPEN); }

	@LuaFunction(mainThread = true)
	public final void setOpen(boolean open) {
		BlockState s = be.getCachedState();
		if (be.getWorld() != null && !be.isRemoved() && s.get(BlindsBlock.OPEN) != open) {
			be.getWorld().setBlockState(be.getPos(), s.with(BlindsBlock.OPEN, open), 3);
		}
	}

	@LuaFunction(mainThread = true)
	public final boolean toggle() {
		setOpen(!isOpen());
		return isOpen();
	}
}
