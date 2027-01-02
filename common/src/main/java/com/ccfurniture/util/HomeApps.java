package com.ccfurniture.util;

/**
 * What one HomeView keeps for its apps: the chosen screen face, the timer, the alarm and the notes. Times are world ticks
 * (timer) and minutes since midnight (alarm).
 */
public final class HomeApps {
	public static final int FACE_DIGITAL = 0, FACE_ANALOG = 1, FACE_FLIP = 2, FACE_WEATHER = 3, FACES = 4;
	public static final int IDLE = 0, RUNNING = 1, PAUSED = 2;
	public static final int RING_NONE = 0, RING_TIMER = 1, RING_ALARM = 2;
	public static final int MIN_TIMER = 10, MAX_TIMER = 99 * 60 + 59;
	/** How long it rings if nobody presses Stop (30 seconds). */
	public static final int RING_TICKS = 600;
	public static final int NOTES = 8, NOTE_LEN = 40;

	public int face;
	/** The timer's set length in seconds. */
	public int timerSet = 300;
	public int timerState;
	/** RUNNING: the world time it ends at. */
	public long timerEnd;
	/** PAUSED: ticks left. */
	public long timerLeft;
	public int alarmMinute = 7 * 60;
	public boolean alarmOn;
	public int ringing;
	public long ringUntil;
	public final String[] notes = new String[NOTES];
	/** The minute seen on the last tick, -1 when unknown (just loaded, or the time source changed). Not saved. */
	private int lastMinute = -1;

	public HomeApps() { java.util.Arrays.fill(notes, ""); }

	public long ticksLeft(long now) {
		return switch (timerState) {
			case RUNNING -> Math.max(0, timerEnd - now);
			case PAUSED -> timerLeft;
			default -> timerSet * 20L;
		};
	}

	/** Seconds to show, rounded up so it reaches 0 only when done. */
	public int secondsLeft(long now) { return (int) Math.min(MAX_TIMER, (ticksLeft(now) + 19) / 20); }

	/** Changes the set length; only while the timer is not running or paused. */
	public boolean adjustTimer(int seconds) {
		if (timerState != IDLE) return false;
		timerSet = Math.max(MIN_TIMER, Math.min(MAX_TIMER, timerSet + seconds));
		return true;
	}

	public void startPause(long now) {
		if (timerState == RUNNING) {
			timerLeft = ticksLeft(now);
			timerState = PAUSED;
		} else {
			timerEnd = now + ticksLeft(now);
			timerState = RUNNING;
			if (ringing == RING_TIMER) ringing = RING_NONE;
		}
	}

	public void resetTimer() {
		timerState = IDLE;
		if (ringing == RING_TIMER) ringing = RING_NONE;
	}

	public void adjustAlarm(int minutes) {
		alarmMinute = Math.floorMod(alarmMinute + minutes, 1440);
		lastMinute = -1;
	}

	public void toggleAlarm() {
		alarmOn = !alarmOn;
		lastMinute = -1;
		if (!alarmOn && ringing == RING_ALARM) ringing = RING_NONE;
	}

	/** Call when the time source changes, so the jump does not set the alarm off. */
	public void forgetMinute() { lastMinute = -1; }

	public void stopRinging() { ringing = RING_NONE; }

	/**
	 * One server tick.
	 * @return true if something changed that must be saved and sent to clients
	 */
	public boolean tick(long now, int minute) {
		boolean changed = false;
		if (ringing != RING_NONE && now >= ringUntil) {
			ringing = RING_NONE;
			changed = true;
		}
		if (timerState == RUNNING && now >= timerEnd) {
			timerState = IDLE;
			ring(RING_TIMER, now);
			changed = true;
		}
		if (alarmOn && lastMinute >= 0 && minute != lastMinute) {
			// did the clock pass the alarm time since the last tick? (sleeping skips hours; a jump backwards does not count)
			int passed = Math.floorMod(minute - lastMinute, 1440);
			int toAlarm = Math.floorMod(alarmMinute - lastMinute, 1440);
			if (passed <= 720 && toAlarm > 0 && toAlarm <= passed) {
				ring(RING_ALARM, now);
				changed = true;
			}
		}
		lastMinute = minute;
		return changed;
	}

	private void ring(int what, long now) {
		ringing = what;
		ringUntil = now + RING_TICKS;
	}

	/** A note as it may be stored: one line, no formatting codes, not too long. */
	public static String cleanNote(String text) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < text.length() && sb.length() < NOTE_LEN; i++) {
			char c = text.charAt(i);
			if (c >= 32 && c != 127 && c != '\u00A7') sb.append(c);
		}
		return sb.toString().strip();
	}

	public boolean setNote(int index, String text) {
		if (index < 0 || index >= NOTES) return false;
		notes[index] = cleanNote(text);
		return true;
	}

	/** Keeps loaded values in range. */
	public void sanitize() {
		face = face < 0 || face >= FACES ? FACE_DIGITAL : face;
		timerSet = Math.max(MIN_TIMER, Math.min(MAX_TIMER, timerSet));
		if (timerState < IDLE || timerState > PAUSED) timerState = IDLE;
		timerLeft = Math.max(0, Math.min(MAX_TIMER * 20L, timerLeft));
		alarmMinute = Math.floorMod(alarmMinute, 1440);
		if (ringing < RING_NONE || ringing > RING_ALARM) ringing = RING_NONE;
	}
}
