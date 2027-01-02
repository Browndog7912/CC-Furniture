package com.ccfurniture.util;

/** Shared maths of the HomeView clock faces (the screen and the block draw the same thing). */
public final class ClockFaces {
	/** Degrees clockwise from 12. */
	public static float hourAngle(int minuteOfDay) { return (minuteOfDay % 720) * 0.5f; }

	public static float minuteAngle(int minuteOfDay) { return (minuteOfDay % 60) * 6f; }

	/** The four flip cards: hour tens, hour ones, minute tens, minute ones. A 12 hour clock has no leading 0. */
	public static String[] flipDigits(int minuteOfDay, boolean twentyFourHour) {
		int hour = minuteOfDay / 60, minute = minuteOfDay % 60;
		if (!twentyFourHour) hour = hour % 12 == 0 ? 12 : hour % 12;
		return new String[] {
			hour < 10 && !twentyFourHour ? "" : String.valueOf(hour / 10), String.valueOf(hour % 10),
			String.valueOf(minute / 10), String.valueOf(minute % 10)};
	}

	/** "05:00" from seconds. */
	public static String countdown(int seconds) { return String.format("%02d:%02d", seconds / 60, seconds % 60); }

	private ClockFaces() {}
}
