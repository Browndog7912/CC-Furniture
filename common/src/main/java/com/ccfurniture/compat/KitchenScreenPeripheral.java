package com.ccfurniture.compat;

import com.ccfurniture.blockentity.KitchenScreenBlockEntity;
import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Peripheral type "kitchen_screen": the orders of the restaurant it is linked to. */
public class KitchenScreenPeripheral implements IPeripheral {
	private final KitchenScreenBlockEntity be;

	public KitchenScreenPeripheral(KitchenScreenBlockEntity be) { this.be = be; }

	@Override
	public String getType() { return "kitchen_screen"; }

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof KitchenScreenPeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }

	private RestaurantServerBlockEntity server() throws LuaException {
		RestaurantServerBlockEntity server = be.server();
		if (server == null) throw new LuaException("This kitchen screen isn't linked to a restaurant server");
		return server;
	}

	@LuaFunction(mainThread = true)
	public final boolean isLinked() { return be.server() != null; }

	/** See the restaurant_server peripheral. */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getOrders() throws LuaException { return RestaurantLua.orders(server()); }

	@LuaFunction(mainThread = true)
	public final int getOrderCount() throws LuaException { return server().orders().size(); }

	@LuaFunction(mainThread = true)
	public final void setStatus(int id, String status) throws LuaException { RestaurantLua.setStatus(server(), id, status); }

	/** Table numbers that have asked for staff. */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getStaffCalls() throws LuaException {
		Map<Integer, Object> out = new HashMap<>();
		int i = 0;
		for (int table : server().calls()) out.put(++i, table);
		return out;
	}

	@LuaFunction(mainThread = true)
	public final void clearStaffCalls() throws LuaException { server().clearCalls(); }
}
