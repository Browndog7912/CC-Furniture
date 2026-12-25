package com.ccfurniture.smarthome;

/** A widget a computer added to the smart home server: a switch, button, slider or media control. */
public final class CustomWidget {
	public enum Kind {
		SWITCH, BUTTON, SLIDER, MEDIA;

		public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
	}

	public static final int MAX_ID = 24;
	public static final int MAX_LABEL = 16;
	public static final int MAX_UNIT = 4;
	public static final int MAX_TEXT = 32;
	public static final int LIMIT = 30000; // values sync as 16 bit numbers

	public final String id;
	public final Kind kind;
	public String label = "";
	public int room;
	/** Switch: on. Media: playing. */
	public boolean on;
	/** Slider: the value. Media: the volume (0 - 100). */
	public int value;
	public int min;
	public int max = 100;
	public int step = 1;
	public String unit = "";
	public String title = "";
	public String artist = "";

	public CustomWidget(String id, Kind kind) {
		this.id = id;
		this.kind = kind;
	}

	public void clampValue() {
		value = Math.max(min, Math.min(max, value));
	}

	/** Control characters out, trimmed, at most max characters. */
	public static String clean(String text, int max) {
		if (text == null) return "";
		StringBuilder sb = new StringBuilder();
		for (char ch : text.toCharArray()) if (ch >= 32 && ch != 127 && ch != '\u00A7') sb.append(ch);
		String s = sb.toString().strip();
		return s.length() > max ? s.substring(0, max).strip() : s;
	}

	public static boolean validId(String id) {
		if (id == null || id.isEmpty() || id.length() > MAX_ID) return false;
		for (char ch : id.toCharArray()) if (!(Character.isLetterOrDigit(ch) || ch == '_' || ch == '-' || ch == '.')) return false;
		return true;
	}
}
