package com.ccfurniture.smarthome;

/** The HomeView wallpapers: a vertical gradient each (0xRRGGBB, top and bottom). Used by the GUI and the block's screen. */
public final class Wallpapers {
	public static final int COUNT = 8;
	private static final int[][] COLORS = {
		{0x12151C, 0x232A38}, // midnight
		{0x0C2A4A, 0x2A8AA8}, // ocean
		{0x3E1A44, 0xD0623A}, // sunset
		{0x0E2619, 0x3C7A4E}, // forest
		{0x241A44, 0x7C5CC0}, // lavender
		{0x40182A, 0xC0507A}, // rose
		{0x1C2128, 0x56606E}, // slate
		{0x20304E, 0xE4A464}, // dawn
	};

	public static int top(int i) { return COLORS[clamp(i)][0]; }
	public static int bottom(int i) { return COLORS[clamp(i)][1]; }

	/** The colour t (0 = top, 1 = bottom) of the way down, as 0xRRGGBB. */
	public static int at(int i, float t) {
		int a = top(i), b = bottom(i);
		int r = lerp(a >> 16 & 255, b >> 16 & 255, t);
		int g = lerp(a >> 8 & 255, b >> 8 & 255, t);
		int bl = lerp(a & 255, b & 255, t);
		return r << 16 | g << 8 | bl;
	}

	public static String langKey(int i) { return "gui.cc_furniture.wallpaper_" + clamp(i); }

	private static int lerp(int a, int b, float t) { return Math.round(a + (b - a) * t); }
	private static int clamp(int i) { return Math.max(0, Math.min(COUNT - 1, i)); }

	private Wallpapers() {}
}
