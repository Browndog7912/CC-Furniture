package com.ccfurniture.compat;

import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.smarthome.Scene;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import com.ccfurniture.smarthome.CustomWidget;
import com.ccfurniture.smarthome.WidgetListener;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Peripheral type "smarthome_server". Devices are numbered from 1 in the order they were linked. */
public class SmartHomeServerPeripheral implements IPeripheral {
	private static final String[] ROOMS = {"none", "living_room", "kitchen", "bedroom", "bathroom", "office", "garage", "outside"};
	private final SmartHomeServerBlockEntity be;

	/** "kitchen" and so on for the built-in rooms, "room_8" and up for added ones. */
	private static String roomId(int room) { return room < ROOMS.length ? ROOMS[room] : "room_" + room; }

	/** Every attached computer gets the "smarthome_widget" events. */
	private final Map<IComputerAccess, WidgetListener> listeners = new ConcurrentHashMap<>();

	public SmartHomeServerPeripheral(SmartHomeServerBlockEntity be) { this.be = be; }

	@Override
	public void attach(IComputerAccess computer) {
		WidgetListener listener = new WidgetListener() {
			@Override
			public void onWidgetEvent(String id, String action, Object value) {
				computer.queueEvent("smarthome_widget", computer.getAttachmentName(), id, action, value);
			}

			@Override
			public void onDeviceEvent(int number, String type, String action, Object value) {
				computer.queueEvent("smarthome_device", computer.getAttachmentName(), number, type, action, value);
			}
		};
		listeners.put(computer, listener);
		be.addListener(listener);
	}

	@Override
	public void detach(IComputerAccess computer) {
		WidgetListener listener = listeners.remove(computer);
		if (listener != null) be.removeListener(listener);
	}

	// Event "smarthome_device" (name, number, type, action, value): a smart switch (toggle, new state), smart button (press),
	// motion sensor (motion, true / false) or smart dimmer (level, 0 - 4) that is linked to this server changed.

	/**
	 * What a switch, button, motion sensor or dimmer controls: kind "none", "device" (a device number) or "group"
	 * (a group number). Switch / motion sensor: on and off. Button: toggles. Dimmer: off, or on at that brightness.
	 */
	@LuaFunction(mainThread = true)
	public final void setBinding(int source, String kind, Optional<Integer> number) throws LuaException {
		int i = index(source);
		boolean ok;
		switch (kind.toLowerCase(Locale.ROOT)) {
			case "none" -> ok = be.setBinding(i, null, null);
			case "device" -> ok = be.setBinding(i, index(number.orElseThrow(() -> new LuaException("Which device?"))), null);
			case "group" -> ok = be.setBinding(i, null, groupIndex(number.orElseThrow(() -> new LuaException("Which group?"))));
			default -> throw new LuaException("Kind must be none, device or group");
		}
		if (!ok) throw new LuaException("Can't bind device " + source + " like that");
	}

	// ---- widgets: a computer's own switches, buttons, sliders and media controls on the HomeViews ----
	// Event "smarthome_widget" (name, id, action, value): toggle (new state), press, value (number), playpause (playing),
	// previous, next, volume (0 - 100).

	private int roomOf(Optional<String> room) throws LuaException {
		if (room.isEmpty()) return 0;
		return roomNumber(room.get());
	}

	/** A room by its id ("kitchen") or its custom name, ignoring case. Ids win. */
	private int roomNumber(String room) throws LuaException {
		for (int r = 0; r < SmartHomeServerBlockEntity.ROOMS; r++) if (be.roomExists(r) && roomId(r).equalsIgnoreCase(room)) return r;
		for (int r = 1; r < SmartHomeServerBlockEntity.ROOMS; r++) if (be.roomName(r).equalsIgnoreCase(room)) return r;
		throw new LuaException("Unknown room");
	}

	/** Gives a room a custom name (up to 16 characters); an empty name restores the default. */
	@LuaFunction(mainThread = true)
	public final void setRoomName(String room, String name) throws LuaException {
		int r = roomNumber(room);
		if (r == 0) throw new LuaException("\"none\" can't be renamed");
		be.setRoomName(r, name);
	}

	/** room id -> custom name, for the rooms that have one. */
	@LuaFunction(mainThread = true)
	public final Map<String, String> getRoomNames() {
		Map<String, String> out = new HashMap<>();
		for (int r = 1; r < SmartHomeServerBlockEntity.ROOMS; r++) if (!be.roomName(r).isEmpty()) out.put(roomId(r), be.roomName(r));
		return out;
	}

	/** Adds a room (name up to 16 characters). @return its id, such as "room_8" */
	@LuaFunction(mainThread = true)
	public final String addRoom(Optional<String> name) throws LuaException {
		int r = be.addRoom(name.orElse(""));
		if (r < 0) throw new LuaException("Too many rooms");
		return roomId(r);
	}

	/** Removes an added room; its devices and widgets move to "none". */
	@LuaFunction(mainThread = true)
	public final void removeRoom(String room) throws LuaException {
		if (!be.removeRoom(roomNumber(room))) throw new LuaException("Built-in rooms can't be removed");
	}

	private void add(String id, CustomWidget.Kind kind, String label, Optional<String> room, int min, int max, int step, String unit)
		throws LuaException {
		String error = be.addWidget(id, kind, label, roomOf(room), min, max, step, unit);
		if (error != null) throw new LuaException(error);
	}

	private CustomWidget widget(String id, CustomWidget.Kind... kinds) throws LuaException {
		CustomWidget w = be.widget(id);
		if (w == null) throw new LuaException("No widget " + id);
		for (CustomWidget.Kind k : kinds) if (w.kind == k) return w;
		throw new LuaException("Widget " + id + " is a " + w.kind.id());
	}

	/** Adds (or updates) a switch. A new switch starts off unless state is given. */
	@LuaFunction(mainThread = true)
	public final void addSwitch(String id, String label, Optional<String> room, Optional<Boolean> state) throws LuaException {
		add(id, CustomWidget.Kind.SWITCH, label, room, 0, 1, 1, "");
		if (state.isPresent()) be.setWidgetOn(be.widget(id), state.get());
	}

	@LuaFunction(mainThread = true)
	public final void addButton(String id, String label, Optional<String> room) throws LuaException {
		add(id, CustomWidget.Kind.BUTTON, label, room, 0, 1, 1, "");
	}

	/** A number between min and max moved in steps (default 1); unit is up to 4 characters such as "%". */
	@LuaFunction(mainThread = true)
	public final void addSlider(String id, String label, int min, int max, Optional<Integer> step, Optional<String> unit,
	                            Optional<String> room) throws LuaException {
		if (max <= min) throw new LuaException("max must be greater than min");
		add(id, CustomWidget.Kind.SLIDER, label, room, min, max, step.orElse(1), unit.orElse(""));
	}

	/** Play / pause, previous, next and volume. */
	@LuaFunction(mainThread = true)
	public final void addMedia(String id, String label, Optional<String> room) throws LuaException {
		add(id, CustomWidget.Kind.MEDIA, label, room, 0, 100, 10, "");
	}

	@LuaFunction(mainThread = true)
	public final boolean removeWidget(String id) { return be.removeWidget(id); }

	@LuaFunction(mainThread = true)
	public final void clearWidgets() { be.clearWidgets(); }

	/** Switch: on / off. Media: playing / paused. */
	@LuaFunction(mainThread = true)
	public final void setWidgetState(String id, boolean on) throws LuaException {
		be.setWidgetOn(widget(id, CustomWidget.Kind.SWITCH, CustomWidget.Kind.MEDIA), on);
	}

	/** Slider: its value. Media: the volume (0 - 100). */
	@LuaFunction(mainThread = true)
	public final void setWidgetValue(String id, int value) throws LuaException {
		be.setWidgetValue(widget(id, CustomWidget.Kind.SLIDER, CustomWidget.Kind.MEDIA), value);
	}

	@LuaFunction(mainThread = true)
	public final void setWidgetLabel(String id, String label) throws LuaException {
		be.setWidgetLabel(widget(id, CustomWidget.Kind.values()), label);
	}

	@LuaFunction(mainThread = true)
	public final void setWidgetRoom(String id, String room) throws LuaException {
		be.setWidgetRoom(widget(id, CustomWidget.Kind.values()), roomOf(Optional.of(room)));
	}

	/** What a media widget shows: a table with any of title, artist, playing (boolean) and volume (0 - 100). */
	@LuaFunction(mainThread = true)
	public final void setMedia(String id, Map<?, ?> info) throws LuaException {
		CustomWidget w = widget(id, CustomWidget.Kind.MEDIA);
		Object title = info.get("title"), artist = info.get("artist"), playing = info.get("playing"), volume = info.get("volume");
		if (title != null || artist != null) {
			be.setWidgetText(w, title == null ? w.title : title.toString(), artist == null ? w.artist : artist.toString());
		}
		if (playing instanceof Boolean b) be.setWidgetOn(w, b);
		if (volume instanceof Number n) be.setWidgetValue(w, (int) Math.round(n.doubleValue()));
	}

	/** id -> {kind, label, room, on, value, min, max, step, unit, title, artist} */
	@LuaFunction(mainThread = true)
	public final Map<String, Object> getWidgets() {
		Map<String, Object> out = new HashMap<>();
		for (CustomWidget w : be.widgets()) {
			Map<String, Object> info = new HashMap<>();
			info.put("kind", w.kind.id());
			info.put("label", w.label);
			info.put("room", roomId(w.room));
			if (w.kind == CustomWidget.Kind.SWITCH || w.kind == CustomWidget.Kind.MEDIA) info.put(w.kind == CustomWidget.Kind.MEDIA ? "playing" : "on", w.on);
			if (w.kind == CustomWidget.Kind.SLIDER) {
				info.put("value", w.value);
				info.put("min", w.min);
				info.put("max", w.max);
				info.put("step", w.step);
				info.put("unit", w.unit);
			}
			if (w.kind == CustomWidget.Kind.MEDIA) {
				info.put("volume", w.value);
				info.put("title", w.title);
				info.put("artist", w.artist);
			}
			out.put(w.id, info);
		}
		return out;
	}

	@Override
	public String getType() { return "smarthome_server"; }

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof SmartHomeServerPeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }

	/** number -> {type, room, on, x, y, z, temperature (thermostats only)}; x/y/z are offsets from the server. */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getDevices() {
		Map<Integer, Object> out = new HashMap<>();
		for (var e : be.entries()) {
			var d = be.devices().get(e.index());
			Map<String, Object> info = new HashMap<>();
			info.put("type", e.type().id);
			info.put("room", roomId(e.room()));
			info.put("on", e.on());
			int group = be.groupOfDevice(e.index());
			if (e.type().isSource()) {
				int tk = be.targetKind(e.index());
				if (tk != 0) {
					Map<String, Object> target = new HashMap<>();
					target.put("kind", tk == 2 ? "group" : "device");
					target.put("number", be.targetIndex(e.index()) + 1);
					info.put("target", target);
				}
				if (e.type() == com.ccfurniture.smarthome.DeviceType.SMART_DIMMER) info.put("level", e.detail());
			}
			if (group >= 0) info.put("group", group + 1);
			info.put("name", e.name().isEmpty() ? defaultName(e) : e.name());
			info.put("x", d.pos.getX() - be.getPos().getX());
			info.put("y", d.pos.getY() - be.getPos().getY());
			info.put("z", d.pos.getZ() - be.getPos().getZ());
			if (e.type() == com.ccfurniture.smarthome.DeviceType.THERMOSTAT && e.detail() > -100) info.put("temperature", e.detail());
			if (e.type() == com.ccfurniture.smarthome.DeviceType.THERMOSTAT) {
				info.put("target", e.extra() / 10);
				info.put("mode", com.ccfurniture.climate.Climate.Mode.values()[e.extra() % 10].id());
			}
			if (e.type().isSmartLight()) {
				info.put("brightness", e.detail() % 10);
				info.put("color", net.minecraft.util.DyeColor.byId(e.detail() / 10).getName());
			}
			out.put(e.index() + 1, info);
		}
		return out;
	}

	// ---- light groups: lights controlled as one (the HomeViews show the group instead of its lights) ----

	private int groupIndex(int number) throws LuaException {
		if (be.groupAt(number - 1) == null) throw new LuaException("No group " + number);
		return number - 1;
	}

	/** number -> {name, room, on, count, devices = {device numbers}, brightness / color if it has smart lights} */
	@LuaFunction(mainThread = true)
	public final Map<Integer, Object> getGroups() {
		Map<Integer, Object> out = new HashMap<>();
		for (int g = 0; g < be.groups().size(); g++) {
			Map<String, Object> info = new HashMap<>();
			info.put("name", be.groups().get(g).name);
			info.put("room", roomId(be.groupRoom(g)));
			info.put("on", be.groupOn(g));
			Map<Integer, Integer> devices = new HashMap<>();
			int n = 0;
			for (int i : be.memberDevices(g)) devices.put(++n, i + 1);
			info.put("count", n);
			info.put("devices", devices);
			int detail = be.groupDetail(g);
			if (detail > -100) {
				info.put("brightness", detail % 10);
				info.put("color", net.minecraft.util.DyeColor.byId(detail / 10).getName());
			}
			out.put(g + 1, info);
		}
		return out;
	}

	/** @return the new group's number */
	@LuaFunction(mainThread = true)
	public final int createGroup(Optional<String> name) throws LuaException {
		int g = be.createGroup(name.orElse(""));
		if (g < 0) throw new LuaException("Too many groups (max " + SmartHomeServerBlockEntity.MAX_GROUPS + ")");
		return g + 1;
	}

	@LuaFunction(mainThread = true)
	public final void deleteGroup(int group) throws LuaException { be.deleteGroup(groupIndex(group)); }

	@LuaFunction(mainThread = true)
	public final void renameGroup(int group, String name) throws LuaException { be.renameGroup(groupIndex(group), name); }

	/** Puts a light (device number) into a group; it leaves the group it was in. */
	@LuaFunction(mainThread = true)
	public final void addToGroup(int group, int device) throws LuaException {
		if (!be.setMember(groupIndex(group), index(device), true)) throw new LuaException("Device " + device + " is not a light");
	}

	@LuaFunction(mainThread = true)
	public final void removeFromGroup(int device) throws LuaException {
		int g = be.groupOfDevice(index(device));
		if (g >= 0) be.setMember(g, index(device), false);
	}

	@LuaFunction(mainThread = true)
	public final void setGroupPower(int group, boolean on) throws LuaException { be.setGroupPower(groupIndex(group), on); }

	@LuaFunction(mainThread = true)
	public final void setGroupBrightness(int group, int brightness) throws LuaException {
		if (brightness < 1 || brightness > 4) throw new LuaException("Brightness must be 1 to 4");
		if (!be.setGroupBrightness(groupIndex(group), brightness)) throw new LuaException("The group has no smart lights");
	}

	@LuaFunction(mainThread = true)
	public final void setGroupColor(int group, String color) throws LuaException {
		net.minecraft.util.DyeColor dye = net.minecraft.util.DyeColor.byName(color.toLowerCase(Locale.ROOT), null);
		if (dye == null) throw new LuaException("Unknown colour");
		if (!be.setGroupColor(groupIndex(group), dye)) throw new LuaException("The group has no smart lights");
	}

	private static String defaultName(com.ccfurniture.blockentity.SmartHomeServerBlockEntity.Entry e) {
		StringBuilder base = new StringBuilder();
		for (String word : e.type().id.split("_")) {
			if (base.length() > 0) base.append(' ');
			base.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return e.number() > 0 ? base + " " + e.number() : base.toString();
	}

	/** Gives a device a display name (up to 16 characters); an empty name restores the default. */
	@LuaFunction(mainThread = true)
	public final void setName(int number, String name) throws LuaException {
		be.setName(index(number), name);
	}

	/** Thermostats only: target temperature in degrees Celsius (clamped to the thermostat's range). */
	@LuaFunction(mainThread = true)
	public final void setTarget(int number, int celsius) throws LuaException {
		if (!be.setTarget(index(number), celsius)) throw new LuaException("Device " + number + " is not a thermostat");
	}

	/** Thermostats only: "off", "cool", "heat" or "auto". */
	@LuaFunction(mainThread = true)
	public final void setMode(int number, String mode) throws LuaException {
		for (com.ccfurniture.climate.Climate.Mode m : com.ccfurniture.climate.Climate.Mode.values()) {
			if (m.id().equals(mode.toLowerCase(Locale.ROOT))) {
				if (!be.setThermostatMode(index(number), m)) throw new LuaException("Device " + number + " is not a thermostat");
				return;
			}
		}
		throw new LuaException("Mode must be off, cool, heat or auto");
	}

	private int index(int number) throws LuaException {
		if (number < 1 || number > be.devices().size()) throw new LuaException("No device " + number);
		return number - 1;
	}

	/** Switches a device on or off (machines can only be started; blinds: on = open). */
	@LuaFunction(mainThread = true)
	public final void setPower(int number, boolean on) throws LuaException {
		String error = be.setPower(index(number), on);
		if (error != null) throw new LuaException("Couldn't switch device " + number);
	}

	@LuaFunction(mainThread = true)
	public final void toggle(int number) throws LuaException {
		String error = be.toggle(index(number));
		if (error != null) throw new LuaException("Couldn't switch device " + number);
	}

	/** Smart lights only: brightness 1 - 4. */
	@LuaFunction(mainThread = true)
	public final void setBrightness(int number, int brightness) throws LuaException {
		if (brightness < 1 || brightness > 4) throw new LuaException("Brightness must be 1 to 4");
		if (!be.setBrightness(index(number), brightness)) throw new LuaException("Device " + number + " is not a smart light");
	}

	/** Smart lights only: a dye colour name such as "red" or "light_blue". */
	@LuaFunction(mainThread = true)
	public final void setColor(int number, String color) throws LuaException {
		net.minecraft.util.DyeColor dye = net.minecraft.util.DyeColor.byName(color.toLowerCase(Locale.ROOT), null);
		if (dye == null) throw new LuaException("Unknown colour");
		if (!be.setColor(index(number), dye)) throw new LuaException("Device " + number + " is not a smart light");
	}

	/** "none", "living_room", "kitchen", "bedroom", "bathroom", "office", "garage" or "outside". */
	@LuaFunction(mainThread = true)
	public final void setRoom(int number, String room) throws LuaException {
		be.setRoom(index(number), roomNumber(room));
	}

	/** "all_off", "morning" or "night". */
	@LuaFunction(mainThread = true)
	public final void runScene(String scene) throws LuaException {
		for (Scene s : Scene.values()) {
			if (s.id.equals(scene.toLowerCase(Locale.ROOT))) {
				be.runScene(s);
				return;
			}
		}
		throw new LuaException("Scene must be all_off, morning or night");
	}

	@LuaFunction(mainThread = true)
	public final boolean getGuestAccess() { return be.guests(); }

	@LuaFunction(mainThread = true)
	public final void setGuestAccess(boolean allowed) { be.setGuests(allowed); }

	@LuaFunction(mainThread = true)
	public final boolean getAutoMorning() { return be.autoMorning(); }

	@LuaFunction(mainThread = true)
	public final void setAutoMorning(boolean on) { be.setAutoMorning(on); }

	@LuaFunction(mainThread = true)
	public final boolean getAutoNight() { return be.autoNight(); }

	@LuaFunction(mainThread = true)
	public final void setAutoNight(boolean on) { be.setAutoNight(on); }
}
