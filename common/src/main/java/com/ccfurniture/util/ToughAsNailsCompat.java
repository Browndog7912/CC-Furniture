package com.ccfurniture.util;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.CCFurniture;
import net.minecraft.entity.player.PlayerEntity;

import java.lang.reflect.Method;

/**
 * Optional Tough As Nails support for drinking straight from a block. Uses reflection so TAN is not needed
 * to build or run. Bottles do not go through here: they restore thirst through TAN's item tags
 * (data/toughasnails/tags/items).
 */
public final class ToughAsNailsCompat {
	public enum Result { DRANK, NOT_THIRSTY, UNAVAILABLE }

	private static final int MAX_THIRST = 20;
	private static boolean warned = false;

	public static boolean isLoaded() {
		return Platform.isModLoaded("toughasnails");
	}

	/** Adds thirst and hydration to a player (server side). */
	public static Result drink(PlayerEntity player, int thirst, float hydration) {
		if (!isLoaded()) return Result.UNAVAILABLE;
		try {
			Class<?> helper = Class.forName("toughasnails.api.thirst.ThirstHelper");
			Class<?> type = Class.forName("toughasnails.api.thirst.IThirst");
			Object data = null;
			for (Method m : helper.getMethods()) {
				if (m.getName().equals("getThirst") && m.getParameterCount() == 1) {
					data = m.invoke(null, player);
					break;
				}
			}
			if (data == null) throw new NoSuchMethodException("ThirstHelper.getThirst(player)");

			int current = (int) type.getMethod("getThirst").invoke(data);
			if (current >= MAX_THIRST) return Result.NOT_THIRSTY;
			float currentHydration = (float) type.getMethod("getHydration").invoke(data);
			int next = Math.min(MAX_THIRST, current + thirst);
			type.getMethod("setThirst", int.class).invoke(data, next);
			type.getMethod("setHydration", float.class).invoke(data, Math.min(next, currentHydration + hydration));
			return Result.DRANK;
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			if (!warned) {
				warned = true;
				CCFurniture.LOGGER.warn("Could not use the Tough As Nails thirst API", e);
			}
			return Result.UNAVAILABLE;
		}
	}

	private ToughAsNailsCompat() {}
}
