package com.ccfurniture.smarthome;

/** What a scene does to the devices of the home. */
public enum Scene {
	ALL_OFF("all_off"), MORNING("morning"), NIGHT("night");

	public final String id;

	Scene(String id) { this.id = id; }

	public static Scene byOrdinal(int ordinal) {
		Scene[] all = values();
		return ordinal >= 0 && ordinal < all.length ? all[ordinal] : ALL_OFF;
	}
}
