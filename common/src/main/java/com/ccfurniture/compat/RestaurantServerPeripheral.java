package com.ccfurniture.compat;

import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Peripheral type "restaurant_server". */
public class RestaurantServerPeripheral implements IPeripheral {
	private static final String[] CATEGORY = {"entree", "drinks", "sides", "dessert"};
	private final RestaurantServerBlockEntity be;

	public RestaurantServerPeripheral(RestaurantServerBlockEntity be) { this.be = be; }

	@Override
	public String getType() { return "restaurant_server"; }

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof RestaurantServerPeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }

	/** number -> {id, table, status ("waiting", "cooking", "ready"), age (seconds), items = {number -> {name, displayName, count}}} */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getOrders() { return RestaurantLua.orders(be); }

	@LuaFunction(mainThread = true)
	public final int getOrderCount() { return be.orders().size(); }

	/** Moves an order forward: "cooking", "ready" or "served" (which removes it). */
	@LuaFunction(mainThread = true)
	public final void setStatus(int id, String status) throws LuaException { RestaurantLua.setStatus(be, id, status); }

	/** number -> {name, displayName, price, category ("entree", "drinks", "sides", "dessert")} */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getMenu() {
		Map<Integer, Object> out = new HashMap<>();
		int n = 0;
		for (int i = 0; i < RestaurantServerBlockEntity.MENU; i++) {
			if (!be.available(i)) continue;
			out.put(++n, dish(i));
		}
		return out;
	}

	private Map<String, Object> dish(int i) {
		Map<String, Object> info = new HashMap<>();
		info.put("name", Registries.ITEM.getId(be.dish(i).getItem()).toString());
		info.put("displayName", be.dish(i).getName().getString());
		info.put("price", be.price(i));
		info.put("category", CATEGORY[be.category(i)]);
		return info;
	}

	/** Today's random pick (same fields as getMenu), or nil if the menu is empty. */
	@Nullable
	@LuaFunction(mainThread = true)
	public final Map<String, Object> getTodaysPick() {
		int pick = be.todaysPick();
		return pick < 0 ? null : dish(pick);
	}

	@LuaFunction(mainThread = true)
	public final void rerollTodaysPick() { be.rerollPick(); }

	@LuaFunction(mainThread = true)
	public final Map<String, Object> getCurrency() { return LuaUtil.describe(be.getCurrency()); }

	/** The currency waiting to be collected from the server. */
	@LuaFunction(mainThread = true)
	public final int getEarnings() { return be.getEarnings(); }

	/** table number -> {x, y, z} offsets from the server. */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getTables() {
		Map<Integer, Object> out = new HashMap<>();
		for (Map.Entry<BlockPos, Integer> e : be.tableList()) {
			Map<String, Object> info = new HashMap<>();
			info.put("x", e.getKey().getX() - be.getPos().getX());
			info.put("y", e.getKey().getY() - be.getPos().getY());
			info.put("z", e.getKey().getZ() - be.getPos().getZ());
			out.put(e.getValue(), info);
		}
		return out;
	}

	/** Table numbers that have asked for staff. */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getStaffCalls() {
		Map<Integer, Object> out = new HashMap<>();
		int i = 0;
		for (int table : be.calls()) out.put(++i, table);
		return out;
	}

	@LuaFunction(mainThread = true)
	public final void clearStaffCalls() { be.clearCalls(); }
}
