package com.ccfurniture.compat;

import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
import com.ccfurniture.restaurant.KitchenOrder;
import dan200.computercraft.api.lua.LuaException;
import net.minecraft.registry.Registries;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Shared by the restaurant peripherals. */
final class RestaurantLua {
	private static final String[] STATUS = {"waiting", "cooking", "ready"};

	/** number -> {id, table, status ("waiting", "cooking", "ready"), age (seconds), items = {number -> {name, displayName, count}}} */
	static Map<Integer, Object> orders(RestaurantServerBlockEntity be) {
		Map<Integer, Object> out = new HashMap<>();
		List<KitchenOrder> orders = be.orders();
		for (int i = 0; i < orders.size(); i++) {
			KitchenOrder o = orders.get(i);
			Map<String, Object> info = new HashMap<>();
			info.put("id", o.id);
			info.put("table", o.table);
			info.put("status", STATUS[o.status]);
			info.put("age", be.ageSeconds(o));
			Map<Integer, Object> items = new HashMap<>();
			int n = 0;
			for (int m = 0; m < RestaurantServerBlockEntity.MENU; m++) {
				if (o.qty[m] <= 0) continue;
				Map<String, Object> line = new HashMap<>();
				line.put("name", Registries.ITEM.getId(be.dish(m).getItem()).toString());
				line.put("displayName", be.dish(m).getName().getString());
				line.put("count", o.qty[m]);
				items.put(++n, line);
			}
			info.put("items", items);
			out.put(i + 1, info);
		}
		return out;
	}

	/** Moves an order forward: "cooking", "ready" or "served" (which removes it). Orders can't go back. */
	static void setStatus(RestaurantServerBlockEntity be, int id, String status) throws LuaException {
		int target = switch (status.toLowerCase(Locale.ROOT)) {
			case "cooking" -> KitchenOrder.COOKING;
			case "ready" -> KitchenOrder.READY;
			case "served" -> KitchenOrder.SERVED;
			default -> throw new LuaException("Status must be cooking, ready or served");
		};
		boolean found = false;
		for (KitchenOrder o : be.orders()) if (o.id == id) found = true;
		if (!found) throw new LuaException("No order with id " + id);
		if (!be.advanceTo(id, target)) throw new LuaException("The order is already past that status");
	}

	private RestaurantLua() {}
}
