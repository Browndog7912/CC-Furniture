package com.ccfurniture.smarthome;

/** The kinds of appliance a smart home server can control. */
public enum DeviceType {
	DESK_LAMP("desk_lamp", Kind.POWER),
	FLOOR_LAMP("floor_lamp", Kind.POWER),
	CEILING_LIGHT("ceiling_light", Kind.POWER),
	WALL_LIGHT("wall_light", Kind.POWER),
	FAN("fan", Kind.POWER),
	CEILING_FAN("ceiling_fan", Kind.POWER),
	BLINDS("blinds", Kind.POWER),
	AIR_CONDITIONER("air_conditioner", Kind.POWER),
	HEATER("heater", Kind.POWER),
	THERMOSTAT("thermostat", Kind.POWER),
	DISHWASHER("dishwasher", Kind.MACHINE),
	WASHING_MACHINE("washing_machine", Kind.MACHINE),
	MICROWAVE("microwave", Kind.MACHINE),
	COFFEE_MAKER("coffee_maker", Kind.MACHINE),
	TOASTER("toaster", Kind.MACHINE),
	BLENDER("blender", Kind.MACHINE),
	WAFFLE_MAKER("waffle_maker", Kind.MACHINE);

	/** POWER devices switch on and off (blinds: open and closed); MACHINE devices can only be started. */
	public enum Kind { POWER, MACHINE }

	public final String id;
	public final Kind kind;

	DeviceType(String id, Kind kind) {
		this.id = id;
		this.kind = kind;
	}

	public boolean isLight() { return this == DESK_LAMP || this == FLOOR_LAMP || isSmartLight(); }

	/** Lights with brightness and colour. */
	public boolean isSmartLight() { return this == CEILING_LIGHT || this == WALL_LIGHT; }

	public String langKey() { return "gui.cc_furniture.device_" + id; }

	public static DeviceType byOrdinal(int ordinal) {
		DeviceType[] all = values();
		return ordinal >= 0 && ordinal < all.length ? all[ordinal] : DESK_LAMP;
	}
}
