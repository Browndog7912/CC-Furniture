package com.ccfurniture;

import net.fabricmc.loader.api.FabricLoader;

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

	/** Furthest an air conditioner or heater can be from its thermostat, in blocks (1 - 256). */
	public static int thermostatMaxDistance = DEFAULT_THERMOSTAT_MAX_DISTANCE;
	/** Most units one thermostat can control (1 - 64). */
	public static int thermostatMaxUnits = DEFAULT_THERMOSTAT_MAX_UNITS;
	/** Furthest a table screen can be from its kitchen order screen, in blocks (1 - 256). */
	public static int kitchenMaxDistance = DEFAULT_KITCHEN_MAX_DISTANCE;

	private static final String FILE_NAME = "cc_furniture.properties";

	public static void load() {
		Path file = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
		if (Files.exists(file)) {
			Properties props = new Properties();
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				props.load(reader);
			} catch (IOException | IllegalArgumentException e) {
				CCFurniture.LOGGER.warn("Could not read {}, using the default settings", file, e);
				return;
			}
			thermostatMaxDistance = readInt(props, "thermostat_max_distance", DEFAULT_THERMOSTAT_MAX_DISTANCE, 1, 256);
			thermostatMaxUnits = readInt(props, "thermostat_max_units", DEFAULT_THERMOSTAT_MAX_UNITS, 1, 64);
			kitchenMaxDistance = readInt(props, "kitchen_max_distance", DEFAULT_KITCHEN_MAX_DISTANCE, 1, 256);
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

			# Thermostat: the furthest an air conditioner or heater can be from its thermostat, in blocks (1 - 256).
			thermostat_max_distance=%d

			# Thermostat: the most air conditioners and heaters one thermostat can control (1 - 64).
			# Units that are already linked stay linked if you lower this.
			thermostat_max_units=%d

			# Restaurant: the furthest a table screen can be from its kitchen order screen, in blocks (1 - 256).
			kitchen_max_distance=%d
			""".formatted(DEFAULT_THERMOSTAT_MAX_DISTANCE, DEFAULT_THERMOSTAT_MAX_UNITS, DEFAULT_KITCHEN_MAX_DISTANCE);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, text, StandardCharsets.UTF_8);
		} catch (IOException e) {
			CCFurniture.LOGGER.warn("Could not write {}", file, e);
		}
	}

	private CCFurnitureConfig() {}
}
