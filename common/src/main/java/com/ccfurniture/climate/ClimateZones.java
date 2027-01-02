package com.ccfurniture.climate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Which players are currently near a running unit. Units re-mark nearby players every PERIOD ticks, so a
 * mark simply expires when the unit stops, breaks or unloads. Server thread only.
 */
public final class ClimateZones {
	public static final int PERIOD = 10;
	private static final int LIFETIME = PERIOD * 3;

	private static final class Zone {
		long coolAt = Long.MIN_VALUE / 2, heatAt = Long.MIN_VALUE / 2;
		int coolTo, heatTo;
	}

	private static final Map<UUID, Zone> ZONES = new HashMap<>();

	public static void mark(UUID player, long time, boolean heating, int target) {
		Zone zone = ZONES.computeIfAbsent(player, id -> new Zone());
		// several units in the same round: the strongest one wins
		if (heating) {
			zone.heatTo = zone.heatAt == time ? Math.max(zone.heatTo, target) : target;
			zone.heatAt = time;
		} else {
			zone.coolTo = zone.coolAt == time ? Math.min(zone.coolTo, target) : target;
			zone.coolAt = time;
		}
	}

	/** Moves a temperature level towards the target of nearby units: coolers only lower it, heaters only raise it. */
	public static int adjust(UUID player, long time, int level) {
		Zone zone = ZONES.get(player);
		if (zone == null) return level;
		long coolAge = time - zone.coolAt;
		long heatAge = time - zone.heatAt;
		if (coolAge >= 0 && coolAge <= LIFETIME) level = Math.min(level, Climate.levelOfTarget(zone.coolTo));
		if (heatAge >= 0 && heatAge <= LIFETIME) level = Math.max(level, Climate.levelOfTarget(zone.heatTo));
		return level;
	}

	public static void clear() { ZONES.clear(); }

	private ClimateZones() {}
}
