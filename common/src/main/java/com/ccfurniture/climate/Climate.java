package com.ccfurniture.climate;

import java.util.Locale;

/** Temperature numbers shared by the units, the thermostat and Tough As Nails. */
public final class Climate {
	public static final int MIN_TARGET = 10;
	public static final int MAX_TARGET = 32;
	public static final int DEFAULT_COOL = 20;
	public static final int DEFAULT_HEAT = 23;
	/** How far from a unit it is felt, in blocks. */
	public static final int RANGE = 8;
	public static final int RANGE_VERTICAL = 5;

	/** Typical temperature for each Tough As Nails level: icy, cold, neutral, warm, hot. */
	private static final int[] LEVEL_CELSIUS = {0, 10, 21, 29, 38};

	public enum Mode {
		OFF, COOL, HEAT, AUTO;

		public Mode next() { return values()[(ordinal() + 1) % values().length]; }

		public String id() { return name().toLowerCase(Locale.ROOT); }
	}

	public static int celsiusOfLevel(int level) {
		return LEVEL_CELSIUS[Math.max(0, Math.min(LEVEL_CELSIUS.length - 1, level))];
	}

	/**
	 * The Tough As Nails level a target temperature gives: below 18 cold, 18-25 neutral, above 25 warm.
	 * Never icy or hot, so a thermostat can't hurt anyone.
	 */
	public static int levelOfTarget(int celsius) {
		return celsius < 18 ? 1 : celsius <= 25 ? 2 : 3;
	}

	public static int clampTarget(int celsius) {
		return Math.max(MIN_TARGET, Math.min(MAX_TARGET, celsius));
	}

	private Climate() {}
}
