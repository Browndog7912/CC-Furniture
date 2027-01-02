package com.ccfurniture.compat;

import com.ccfurniture.blockentity.TableScreenBlockEntity;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import org.jetbrains.annotations.Nullable;

/** Peripheral type "table_screen". */
public class TableScreenPeripheral implements IPeripheral {
	private final TableScreenBlockEntity be;

	public TableScreenPeripheral(TableScreenBlockEntity be) { this.be = be; }

	@Override
	public String getType() { return "table_screen"; }

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof TableScreenPeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }

	@LuaFunction(mainThread = true)
	public final boolean isLinked() { return be.server() != null; }

	/** The table number, or 0 when it isn't linked. */
	@LuaFunction(mainThread = true)
	public final int getTable() { return be.server() == null ? 0 : be.getNumber(); }

	/** "unlinked", "idle" (nothing ordered), "waiting", "cooking" or "ready" (the most advanced order). */
	@LuaFunction(mainThread = true)
	public final String getStatus() {
		if (be.server() == null) return "unlinked";
		return switch (be.getStatus()) {
			case TableScreenBlockEntity.WAITING -> "waiting";
			case TableScreenBlockEntity.COOKING -> "cooking";
			case TableScreenBlockEntity.READY -> "ready";
			default -> "idle";
		};
	}
}
