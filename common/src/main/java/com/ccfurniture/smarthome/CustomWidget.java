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

	/** Widget actions: the main one (toggle / press / play-pause), previous, next, down, up. */
	public static final int A_PRIMARY = 0, A_PREV = 1, A_NEXT = 2, A_DEC = 3, A_INC = 4;

	/** What using a widget did: the action computers are told about, and its value (Boolean, Integer or null). */
	public record Used(String action, Object value) {}

	/** A player used one of the widget's controls. @return null if this kind of widget has no such control */
	public Used use(int button) {
		switch (kind) {
			case SWITCH -> {
				if (button != A_PRIMARY) return null;
				on = !on;
				return new Used("toggle", on);
			}
			case BUTTON -> { return button == A_PRIMARY ? new Used("press", true) : null; }
			case SLIDER -> {
				if (button != A_DEC && button != A_INC) return null;
				value += button == A_INC ? step : -step;
				clampValue();
				return new Used("value", value);
			}
			default -> {
				switch (button) {
					case A_PRIMARY -> {
						on = !on;
						return new Used("playpause", on);
					}
					case A_PREV -> { return new Used("previous", null); }
					case A_NEXT -> { return new Used("next", null); }
					case A_DEC, A_INC -> {
						value += button == A_INC ? 10 : -10;
						clampValue();
						return new Used("volume", value);
					}
					default -> { return null; }
				}
			}
		}
	}

	/** The slider bar was clicked: pos 0 - 20 along it. */
	public Used slide(int pos) {
		if (kind != Kind.SLIDER || pos < 0 || pos > 20) return null;
		double raw = min + (max - min) * pos / 20.0;
		value = min + (int) Math.round((raw - min) / step) * step;
		clampValue();
		return new Used("value", value);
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
