package com.ccfurniture.climate;

import com.ccfurniture.CCFurniture;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Optional Tough As Nails temperature support, by reflection so TAN is not needed to build or run.
 * Registers a player temperature modifier (the same hook TAN's own thermoregulator uses).
 */
public final class ClimateCompat {
	private static boolean hooked = false;
	private static boolean warned = false;
	private static Method atPos;

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> hook());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ClimateZones.clear());
	}

	private static boolean isLoaded() {
		return FabricLoader.getInstance().isModLoaded("toughasnails");
	}

	/** Runs once, after every mod has initialised. */
	private static void hook() {
		if (hooked || !isLoaded()) return;
		try {
			Class<?> helper = Class.forName("toughasnails.api.temperature.TemperatureHelper");
			Class<?> type = Class.forName("toughasnails.api.temperature.IPlayerTemperatureModifier");
			Object modifier = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) ->
				switch (method.getName()) {
					case "modify" -> modify((PlayerEntity) args[0], (Enum<?>) args[1]);
					case "equals" -> proxy == args[0];
					case "hashCode" -> System.identityHashCode(proxy);
					default -> "CC: Furniture climate modifier";
				});
			helper.getMethod("registerPlayerTemperatureModifier", type).invoke(null, modifier);
			hooked = true;
			CCFurniture.LOGGER.info("Tough As Nails found - air conditioners and heaters affect temperature.");
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			warn(e);
		}
	}

	private static Object modify(PlayerEntity player, Enum<?> current) {
		int level = ClimateZones.adjust(player.getUuid(), player.getWorld().getTime(), current.ordinal());
		return current.getDeclaringClass().getEnumConstants()[level];
	}

	/** The temperature outside the thermostat's control, in Celsius: from TAN if present, else from the biome. */
	public static int ambientCelsius(World world, BlockPos pos) {
		if (isLoaded()) {
			try {
				if (atPos == null) {
					for (Method m : Class.forName("toughasnails.api.temperature.TemperatureHelper").getMethods()) {
						if (m.getName().equals("getTemperatureAtPos") && m.getParameterCount() == 2) atPos = m;
					}
				}
				if (atPos != null) return Climate.celsiusOfLevel(((Enum<?>) atPos.invoke(null, world, pos)).ordinal());
			} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
				warn(e);
			}
		}
		float t = world.getBiome(pos).value().getTemperature();
		return Climate.celsiusOfLevel(t < 0.15f ? 0 : t < 0.45f ? 1 : t < 0.85f ? 2 : t < 1.0f ? 3 : 4);
	}

	private static void warn(Throwable e) {
		if (!warned) {
			warned = true;
			CCFurniture.LOGGER.warn("Could not use the Tough As Nails temperature API", e);
		}
	}

	private ClimateCompat() {}
}
