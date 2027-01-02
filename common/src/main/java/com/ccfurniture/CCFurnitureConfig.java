package com.ccfurniture;

import com.ccfurniture.platform.Platform;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Settings in {@code config/cc_furniture.properties}, created with the defaults on first start.
 * Changes need a restart. They are read by the server (or the single-player world), so clients don't need a copy.
 */
public final class CCFurnitureConfig {
	public static final int DEFAULT_THERMOSTAT_MAX_DISTANCE = 16;
	public static final int DEFAULT_THERMOSTAT_MAX_UNITS = 8;
	public static final int DEFAULT_KITCHEN_MAX_DISTANCE = 48;
	public static final int DEFAULT_SMARTHOME_MAX_DISTANCE = 64;
	public static final int DEFAULT_SMARTHOME_MAX_DEVICES = 32;
	public static final int DEFAULT_KITCHEN_MAX_SCREENS = 16;
	public static final int DEFAULT_RESTAURANT_MAX_TABLES = 99;
	public static final int DEFAULT_HOTEL_MAX_DISTANCE = 128;
	/** The highest each kind of setting may be set to. */
	private static final int DISTANCE_LIMIT = 10_000, DEVICE_LIMIT = 512, SCREEN_LIMIT = 256, TABLE_LIMIT = 999;

	/** Furthest an air conditioner or heater can be from its thermostat, in blocks. */
	public static int thermostatMaxDistance = DEFAULT_THERMOSTAT_MAX_DISTANCE;
	/** Most units one thermostat can control. */
	public static int thermostatMaxUnits = DEFAULT_THERMOSTAT_MAX_UNITS;
	/** Furthest a kitchen or table screen can be from its restaurant server, in blocks. */
	public static int kitchenMaxDistance = DEFAULT_KITCHEN_MAX_DISTANCE;
	/** Most kitchen screens one restaurant server can have. */
	public static int kitchenMaxScreens = DEFAULT_KITCHEN_MAX_SCREENS;
	/** Most tables one restaurant server can have. */
	public static int restaurantMaxTables = DEFAULT_RESTAURANT_MAX_TABLES;
	/** Furthest a smart home device (or home view) can be from its server, in blocks. */
	public static int smartHomeMaxDistance = DEFAULT_SMARTHOME_MAX_DISTANCE;
	/** Most devices one smart home server can control. */
	public static int smartHomeMaxDevices = DEFAULT_SMARTHOME_MAX_DEVICES;

	/** Furthest a check-in desk or hotel door can be from its hotel server, in blocks. */
	public static int hotelMaxDistance = DEFAULT_HOTEL_MAX_DISTANCE;

	private static final String FILE_NAME = "cc_furniture.properties";

	public static void load() {
		Path file = Platform.configDir().resolve(FILE_NAME);
		if (Files.exists(file)) {
			Properties props = new Properties();
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				props.load(reader);
			} catch (IOException | IllegalArgumentException e) {
				CCFurniture.LOGGER.warn("Could not read {}, using the default settings", file, e);
				return;
			}
			thermostatMaxDistance = readInt(props, "thermostat_max_distance", DEFAULT_THERMOSTAT_MAX_DISTANCE, 1, DISTANCE_LIMIT);
			thermostatMaxUnits = readInt(props, "thermostat_max_units", DEFAULT_THERMOSTAT_MAX_UNITS, 1, DEVICE_LIMIT);
			kitchenMaxDistance = readInt(props, "kitchen_max_distance", DEFAULT_KITCHEN_MAX_DISTANCE, 1, DISTANCE_LIMIT);
			kitchenMaxScreens = readInt(props, "kitchen_max_screens", DEFAULT_KITCHEN_MAX_SCREENS, 1, SCREEN_LIMIT);
			restaurantMaxTables = readInt(props, "restaurant_max_tables", DEFAULT_RESTAURANT_MAX_TABLES, 1, TABLE_LIMIT);
			smartHomeMaxDistance = readInt(props, "smarthome_max_distance", DEFAULT_SMARTHOME_MAX_DISTANCE, 1, DISTANCE_LIMIT);
			smartHomeMaxDevices = readInt(props, "smarthome_max_devices", DEFAULT_SMARTHOME_MAX_DEVICES, 1, DEVICE_LIMIT);
			hotelMaxDistance = readInt(props, "hotel_max_distance", DEFAULT_HOTEL_MAX_DISTANCE, 1, DISTANCE_LIMIT);
			// a file from an older version: rewrite it, keeping the values, so it shows the new settings and limits
			if (!props.containsKey("kitchen_max_screens") || !props.containsKey("hotel_max_distance")) write(file);
		} else {
			write(file);
		}
	}

	private static int readInt(Properties props, String key, int fallback, int min, int max) {
		String text = props.getProperty(key);
		if (text == null) return fallback;
		try {
			int value = Integer.parseInt(text.trim());
			if (value < min || value > max) {
				CCFurniture.LOGGER.warn("{} must be between {} and {}, using {}", key, min, max,
					Math.max(min, Math.min(max, value)));
			}
			return Math.max(min, Math.min(max, value));
		} catch (NumberFormatException e) {
			CCFurniture.LOGGER.warn("{} is not a number ({}), using {}", key, text, fallback);
			return fallback;
		}
	}

	private static void write(Path file) {
		String text = """
			# CC Furniture settings. Restart the game or server after changing anything.
			# Large limits can make a busy server slower. Devices in unloaded chunks can't be reached.

			# Thermostat: the furthest an air conditioner or heater can be from its thermostat, in blocks (1 - 10000).
			thermostat_max_distance=%d

			# Thermostat: the most air conditioners and heaters one thermostat can control (1 - 512).
			# Units that are already linked stay linked if you lower this.
			thermostat_max_units=%d

			# Restaurant: the furthest a kitchen or table screen can be from its restaurant server, in blocks (1 - 10000).
			kitchen_max_distance=%d

			# Restaurant: the most kitchen screens one restaurant server can have (1 - 256).
			kitchen_max_screens=%d

			# Restaurant: the most tables one restaurant server can have (1 - 999).
			restaurant_max_tables=%d

			# Smart home: the furthest a device or home view can be from its smart home server, in blocks (1 - 10000).
			smarthome_max_distance=%d

			# Smart home: the most devices one smart home server can control (1 - 512).
			smarthome_max_devices=%d

			# Hotel: the furthest a check-in desk or hotel door can be from its hotel server, in blocks (1 - 10000).
			hotel_max_distance=%d
			""".formatted(thermostatMaxDistance, thermostatMaxUnits, kitchenMaxDistance, kitchenMaxScreens,
			restaurantMaxTables, smartHomeMaxDistance, smartHomeMaxDevices, hotelMaxDistance);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, text, StandardCharsets.UTF_8);
		} catch (IOException e) {
			CCFurniture.LOGGER.warn("Could not write {}", file, e);
		}
	}

	private CCFurnitureConfig() {}
}
