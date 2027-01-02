package com.ccfurniture.smarthome;

import net.minecraft.screen.PropertyDelegate;

/** Sends a short text through a screen handler's int properties, one character per property (they sync as 16 bit values). */
public final class NameCodec {
	public static final int LEN = 16;

	public static void write(PropertyDelegate data, int offset, String text) { write(data, offset, text, LEN); }

	public static String read(PropertyDelegate data, int offset) { return read(data, offset, LEN); }

	public static void write(PropertyDelegate data, int offset, String text, int len) {
		for (int i = 0; i < len; i++) data.set(offset + i, i < text.length() ? text.charAt(i) : 0);
	}

	public static String read(PropertyDelegate data, int offset, int len) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < len; i++) {
			int v = data.get(offset + i) & 0xFFFF;
			if (v == 0) break;
			sb.append((char) v);
		}
		return sb.toString();
	}

	private NameCodec() {}
}
