package com.ccfurniture.compat;

import com.ccfurniture.blockentity.VendingMachineBlockEntity;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Peripheral type "vending_machine". Read-only, since anyone can put a computer next to a machine. */
public class VendingMachinePeripheral implements IPeripheral {
	private final VendingMachineBlockEntity be;

	public VendingMachinePeripheral(VendingMachineBlockEntity be) { this.be = be; }

	@Override
	public String getType() { return "vending_machine"; }

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof VendingMachinePeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }

	/** product number (1-9) -> {name, displayName, stock, price, currency} for every column in use. */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getProducts() {
		Map<Integer, Object> out = new HashMap<>();
		for (int i = 0; i < VendingMachineBlockEntity.PRODUCTS; i++) {
			Map<String, Object> product = LuaUtil.describe(be.getProduct(i));
			if (product == null) continue;
			product.remove("count");
			product.remove("maxCount");
			product.put("stock", be.getStockCount(i));
			Map<String, Object> currency = LuaUtil.describe(be.getCurrency(i));
			if (currency != null) {
				product.put("price", be.getAmount(i));
				product.put("currency", currency.get("name"));
			}
			out.put(i + 1, product);
		}
		return out;
	}
}
