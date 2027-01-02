package com.ccfurniture.util;

/** Time-of-day maths for the alarm clock. All times are minutes since midnight (0..1439). */
public final class ClockTime {
	/** Minecraft tick 0 is 6:00, and one day is 24000 ticks. */
	public static int fromGameTicks(long timeOfDay) {
		long ticks = Math.floorMod(timeOfDay, 24000L);
		return (int) ((ticks * 1440L / 24000L + 360L) % 1440L);
	}

	/** @param epochMillis a real-world time in milliseconds since 1970, already shifted to the wanted time zone */
	public static int fromEpochMillis(long epochMillis) {
		return (int) Math.floorMod(Math.floorDiv(epochMillis, 60_000L), 1440L);
	}

	/** The server's real-world time of day (its own time zone) in minutes since midnight. */
	public static int serverMinute() {
		long now = System.currentTimeMillis();
		int offset = java.time.ZoneId.systemDefault().getRules().getOffset(java.time.Instant.ofEpochMilli(now)).getTotalSeconds();
		return fromEpochMillis(now + offset * 1000L);
	}

	/** "17:05", or "5:05" with {@link #meridiem} beside it when not in 24 hour mode. */
	public static String format(int minuteOfDay, boolean twentyFourHour) {
		int hour = minuteOfDay / 60;
		int minute = minuteOfDay % 60;
		if (twentyFourHour) return String.format("%02d:%02d", hour, minute);
		int shown = hour % 12 == 0 ? 12 : hour % 12;
		return shown + ":" + String.format("%02d", minute);
	}

	public static String meridiem(int minuteOfDay) {
		return minuteOfDay < 720 ? "AM" : "PM";
	}

	private ClockTime() {}
}
