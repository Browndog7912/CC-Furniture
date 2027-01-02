package com.ccfurniture.blockentity;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.screen.SmartHomeServerScreenHandler;
import com.ccfurniture.smarthome.DoorGroups;
import com.ccfurniture.smarthome.CustomWidget;
import com.ccfurniture.smarthome.DeviceType;
import com.ccfurniture.smarthome.LightCircuits;
import net.minecraft.server.world.ServerWorld;
import com.ccfurniture.smarthome.WidgetListener;
import com.ccfurniture.smarthome.Scene;
import com.ccfurniture.smarthome.SmartDevices;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The smart home's computer: it keeps the list of linked devices (with the room each is in), who may control them,
 * and the automations. Home views and the Smart Home Link talk to it.
 */
public class SmartHomeServerBlockEntity extends ModBlockEntity {
	/** Rooms 0 ("No room") to BUILTIN_ROOMS - 1 always exist; players add the ones from there up to ROOMS - 1. */
	public static final int BUILTIN_ROOMS = 8;
	public static final int ROOMS = 16; // the HomeView syncs which rooms have tiles as 16 bits
	public static final int MAX_NAME = 24;
	public static final int MAX_DEVICE_NAME = 16;

	/** One linked device. */
	public static final class Device {
		public BlockPos pos;
		/** A door device's doors when last looked at, so it can move to another one if its own is broken. */
		List<BlockPos> doorGroup = List.of();
		/** The light circuit this device stands for, or 0. */
		int circuit;
		public int room;
		public String name = "";
		/** The device a switch, button, motion sensor or dimmer controls, by position. */
		@Nullable
		public BlockPos targetDevice;

		Device(BlockPos pos, int room) {
			this.pos = pos;
			this.room = room;
		}
	}

	/** What a view (home view or the settings GUI) shows for one device. */
	public record Entry(int index, DeviceType type, int number, int room, boolean on, int detail, int extra, String name) {}

	public enum LinkResult { LINKED, UNLINKED, TOO_FAR, TOO_MANY, NOT_A_DEVICE }

	@Nullable
	private UUID owner;
	private String ownerName = "";
	private boolean guests = true;
	private boolean autoMorning;
	private boolean autoNight;
	private long lastMorningDay = -1;
	private long lastNightDay = -1;
	private final List<Device> devices = new ArrayList<>();
	/** Custom room names by room number; "" uses the default. Room 0 ("No room") can't be renamed. */
	private final String[] roomNames = new String[ROOMS];
	private final List<CustomWidget> widgets = new ArrayList<>();
	private final java.util.Map<BlockPos, Integer> lastState = new java.util.HashMap<>();
	private final java.util.Set<WidgetListener> listeners = new java.util.concurrent.CopyOnWriteArraySet<>();

	public SmartHomeServerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SMARTHOME_SERVER, pos, state);
	}

	// ---- ownership and access ----
	public void setOwner(PlayerEntity player) {
		owner = player.getUuid();
		ownerName = player.getName().getString();
		markDirty();
		sync();
	}

	public boolean isOwner(PlayerEntity player) { return owner != null && owner.equals(player.getUuid()); }

	public boolean canBreak(PlayerEntity player) { return owner == null || isOwner(player) || player.isCreativeLevelTwoOp(); }

	/** Owner, everyone while guests are allowed, or a creative op. */
	public boolean canControl(PlayerEntity player) { return guests || isOwner(player) || player.isCreativeLevelTwoOp(); }

	public boolean isInReach(PlayerEntity player) {
		return player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
	}

	public String homeName() { return ownerName.isEmpty() ? "" : ownerName; }

	public boolean guests() { return guests; }
	public boolean autoMorning() { return autoMorning; }
	public boolean autoNight() { return autoNight; }

	public void setGuests(boolean value) { guests = value; changed(); }
	public void setAutoMorning(boolean value) { autoMorning = value; changed(); }
	public void setAutoNight(boolean value) { autoNight = value; changed(); }

	// ---- room names ----
	/** The custom name of a room, or "" if it has the default one. */
	public String roomName(int room) {
		return room > 0 && room < ROOMS && roomNames[room] != null ? roomNames[room] : "";
	}

	/** Gives a room a custom name (shared by every HomeView); blank restores the default. */
	public void setRoomName(int room, String name) {
		if (room <= 0 || room >= ROOMS || !roomExists(room)) return;
		String clean = CustomWidget.clean(name, MAX_DEVICE_NAME);
		// a blank name would remove an added room, so it gets its numbered name back
		roomNames[room] = clean.isEmpty() && room >= BUILTIN_ROOMS ? "Room " + room : clean;
		changed();
	}

	/** An added room exists while it has a name. */
	public boolean roomExists(int room) {
		return room >= 0 && room < BUILTIN_ROOMS || !roomName(room).isEmpty();
	}

	/** The next room that exists, going round, for buttons that cycle through them. */
	public int nextRoom(int room) {
		do room = (room + 1) % ROOMS; while (!roomExists(room));
		return room;
	}

	/** Adds a room; a blank name gives "Room 8" and so on. @return its number, or -1 if there are no free slots */
	public int addRoom(String name) {
		for (int r = BUILTIN_ROOMS; r < ROOMS; r++) {
			if (roomExists(r)) continue;
			String clean = CustomWidget.clean(name, MAX_DEVICE_NAME);
			roomNames[r] = clean.isEmpty() ? "Room " + r : clean;
			changed();
			return r;
		}
		return -1;
	}

	/** Removes an added room; what was in it moves to "No room". Built-in rooms can't be removed. */
	public boolean removeRoom(int room) {
		if (room < BUILTIN_ROOMS || room >= ROOMS || !roomExists(room)) return false;
		roomNames[room] = "";
		for (Device d : devices) if (d.room == room) d.room = 0;
		for (CustomWidget w : widgets) if (w.room == room) w.room = 0;
		changed();
		return true;
	}

	// ---- devices ----
	public List<Device> devices() { return devices; }

	public int indexOf(BlockPos devicePos) {
		for (int i = 0; i < devices.size(); i++) if (devices.get(i).pos.equals(devicePos)) return i;
		return -1;
	}

	/** Links the device, or unlinks it if it is already linked. */
	public LinkResult toggleLink(BlockPos devicePos) {
		if (world == null) return LinkResult.TOO_FAR;
		followCircuits();
		followDoors();
		int circuit = circuitAt(devicePos);
		int existing = indexOf(devicePos);
		// any light of a linked circuit counts as linked
		for (int i = 0; existing < 0 && circuit != 0 && i < devices.size(); i++) if (devices.get(i).circuit == circuit) existing = i;
		// nor any door of a linked set of doors
		if (existing < 0 && isDoor(devicePos)) {
			for (BlockPos p : DoorGroups.of(world, devicePos)) if ((existing = indexOf(p)) >= 0) break;
		}
		if (existing >= 0) {
			devices.remove(existing);
			purgeTargets();
			changed();
			return LinkResult.UNLINKED;
		}
		if (SmartDevices.typeOf(world.getBlockState(devicePos)) == null) return LinkResult.NOT_A_DEVICE;
		double max = CCFurnitureConfig.smartHomeMaxDistance;
		if (pos.getSquaredDistance(devicePos) > max * max) return LinkResult.TOO_FAR;
		if (devices.size() >= CCFurnitureConfig.smartHomeMaxDevices) return LinkResult.TOO_MANY;
		Device added = new Device(devicePos.toImmutable(), 0);
		added.circuit = circuit;
		devices.add(added);
		changed();
		return LinkResult.LINKED;
	}

	public void removeDevice(int index) {
		if (index < 0 || index >= devices.size()) return;
		devices.remove(index);
		purgeTargets();
		changed();
	}

	// ---- light circuits ----
	private int circuitAt(BlockPos devicePos) {
		return world instanceof ServerWorld server ? LightCircuits.get(server).idAt(devicePos) : 0;
	}

	/** How many lights the device switches. */
	public int lightCount(int index) {
		if (!(world instanceof ServerWorld server) || index < 0 || index >= devices.size()) return 1;
		return LightCircuits.get(server).size(devices.get(index).pos);
	}

	/**
	 * A light circuit is one device. It moves to another of the circuit's lights if its own is broken or
	 * disconnected, and further devices of the same circuit are folded into the first.
	 */
	private void followCircuits() {
		if (!(world instanceof ServerWorld server)) return;
		LightCircuits circuits = LightCircuits.get(server);
		boolean dirty = false;
		Map<BlockPos, BlockPos> moved = new java.util.HashMap<>();
		for (Device d : devices) {
			int now = circuits.idAt(d.pos);
			if (d.circuit != 0 && now != d.circuit && !circuits.members(d.circuit).isEmpty()) {
				BlockPos to = circuits.members(d.circuit).iterator().next();
				moved.put(d.pos, to);
				d.pos = to;
				now = d.circuit;
				dirty = true;
			}
			if (d.circuit != now) {
				d.circuit = now;
				dirty = true;
			}
		}
		Map<Integer, Device> first = new java.util.HashMap<>();
		for (var it = devices.iterator(); it.hasNext(); ) {
			Device d = it.next();
			if (d.circuit == 0) continue;
			Device keep = first.putIfAbsent(d.circuit, d);
			if (keep == null) continue;
			if (keep.name.isEmpty()) keep.name = d.name;
			if (keep.room == 0) keep.room = d.room;
			moved.put(d.pos, keep.pos);
			it.remove();
			dirty = true;
		}
		if (!dirty) return;
		for (Device d : devices) {
			// at most two steps: to another light of the circuit, then into the device that was kept
			for (int step = 0; step < 2 && d.targetDevice != null && moved.containsKey(d.targetDevice); step++) {
				d.targetDevice = moved.get(d.targetDevice);
			}
		}
		purgeTargets();
		changed();
	}

	// ---- neighbouring doors ----
	private boolean isDoor(BlockPos p) {
		DeviceType type = SmartDevices.typeOf(world.getBlockState(p));
		// the lower half only: that is how devices are stored
		return type != null && type.isDoor() && SmartDevices.canonical(world, p).equals(p);
	}

	/** Like light circuits: doors side by side are one device, which survives losing the door it was linked by. */
	private void followDoors() {
		if (world == null || world.isClient) return;
		Map<BlockPos, BlockPos> moved = new java.util.HashMap<>();
		Map<BlockPos, Device> kept = new java.util.HashMap<>();
		boolean dirty = false;
		for (var it = devices.iterator(); it.hasNext(); ) {
			Device d = it.next();
			if (!world.isChunkLoaded(d.pos)) continue;
			if (!isDoor(d.pos)) {
				BlockPos to = null;
				for (BlockPos p : d.doorGroup) {
					if (world.isChunkLoaded(p) && isDoor(p)) {
						to = p;
						break;
					}
				}
				if (to == null) continue;
				moved.put(d.pos, to);
				d.pos = to;
				dirty = true;
			}
			Device keep = kept.get(d.pos);
			if (keep != null) {
				if (keep.name.isEmpty()) keep.name = d.name;
				if (keep.room == 0) keep.room = d.room;
				moved.put(d.pos, keep.pos);
				it.remove();
				dirty = true;
				continue;
			}
			d.doorGroup = DoorGroups.of(world, d.pos);
			for (BlockPos p : d.doorGroup) kept.put(p, d);
		}
		if (!dirty) return;
		for (Device d : devices) {
			for (int step = 0; step < 2 && d.targetDevice != null && moved.containsKey(d.targetDevice); step++) {
				d.targetDevice = moved.get(d.targetDevice);
			}
		}
		purgeTargets();
		changed();
	}

	private void purgeTargets() {
		for (Device d : devices) {
			if (d.targetDevice != null && indexOf(d.targetDevice) < 0) d.targetDevice = null;
		}
	}

	// ---- doors and the doorbell ----
	/** When the doorbell last rang (world time) and which one; not saved. */
	private long doorbellTime = -1000;
	@Nullable
	private BlockPos doorbell;

	public long doorbellTime() { return doorbellTime; }

	/** The doorbell that rang in the last 10 seconds, as a device index, or -1. */
	public int ringingDoorbell() {
		return world == null || doorbell == null || world.getTime() - doorbellTime >= 200 ? -1 : indexOf(doorbell);
	}

	/** Locks or unlocks a locked smart door. @return false if the device isn't one */
	public boolean setLocked(int index, boolean locked) {
		if (typeAt(index) != DeviceType.LOCKED_SMART_DOOR) return false;
		BlockPos p = devices.get(index).pos;
		if (!(world.getBlockState(p).getBlock() instanceof com.ccfurniture.block.LockedSmartDoorBlock door)) return false;
		for (BlockPos each : DoorGroups.of(world, p)) door.setLocked(world, each, locked);
		return true;
	}

	public boolean toggleLocked(int index) {
		return typeAt(index) == DeviceType.LOCKED_SMART_DOOR
			&& setLocked(index, SmartDevices.detail(world, devices.get(index).pos, DeviceType.LOCKED_SMART_DOOR) == 0);
	}

	/** Anybody outside can press a doorbell, so it must not be able to open a locked door. */
	private static boolean bindable(DeviceType source, @Nullable DeviceType target) {
		return target != null && target.kind == DeviceType.Kind.POWER && !target.isSource()
			&& !(source == DeviceType.DOORBELL && target == DeviceType.LOCKED_SMART_DOOR);
	}

	// ---- bindings: what a switch, button, motion sensor or dimmer controls ----
	/** Next target for a source: none, then each device that can be switched. */
	public void cycleTarget(int index) {
		DeviceType type = typeAt(index);
		if (type == null || !type.isSource()) return;
		Device d = devices.get(index);
		List<BlockPos> candidates = new ArrayList<>();
		candidates.add(null);
		for (int i = 0; i < devices.size(); i++) {
			DeviceType t = typeAt(i);
			if (i != index && bindable(type, t)) candidates.add(devices.get(i).pos);
		}
		int at = candidates.indexOf(d.targetDevice);
		d.targetDevice = candidates.get((at + 1) % candidates.size());
		changed();
	}

	/** Binds a source to a device (by index) or to nothing. */
	public boolean setBinding(int index, @Nullable Integer deviceTarget) {
		DeviceType type = typeAt(index);
		if (type == null || !type.isSource()) return false;
		Device d = devices.get(index);
		d.targetDevice = null;
		if (deviceTarget != null) {
			DeviceType t = typeAt(deviceTarget);
			if (!bindable(type, t) || deviceTarget == index) return false;
			d.targetDevice = devices.get(deviceTarget).pos;
		}
		changed();
		return true;
	}

	/** The index of the device a source controls, or -1. */
	public int targetIndex(int index) {
		if (index < 0 || index >= devices.size()) return -1;
		BlockPos target = devices.get(index).targetDevice;
		return target == null ? -1 : indexOf(target);
	}

	private void applyBinding(int index, DeviceType type, int now) {
		int target = targetIndex(index);
		if (target < 0) return;
		switch (type) {
			case SMART_SWITCH, MOTION_SENSOR -> setPower(target, now != 0);
			case SMART_BUTTON, DOORBELL -> {
				if (now != 0 && bindable(type, typeAt(target))) setPower(target, !deviceOn(target));
			}
			case SMART_DIMMER -> {
				setPower(target, now > 0);
				if (now > 0) setBrightness(target, now);
			}
			default -> {}
		}
	}

	private boolean deviceOn(int i) {
		DeviceType t = typeAt(i);
		return t != null && SmartDevices.isOn(world, devices.get(i).pos, world.getBlockState(devices.get(i).pos), t);
	}

	private static int sourceState(net.minecraft.world.World world, BlockPos pos, DeviceType type) {
		BlockState state = world.getBlockState(pos);
		return switch (type) {
			case SMART_DIMMER -> SmartDevices.detail(world, pos, type);
			default -> SmartDevices.isOn(world, pos, state, type) ? 1 : 0;
		};
	}

	/** Looks at the linked switches, buttons, sensors and dimmers; reacts to changes with their bindings and events. */
	private void pollSources() {
		for (int i = 0; i < devices.size(); i++) {
			DeviceType type = typeAt(i);
			if (type == null || !type.isSource()) continue;
			BlockPos pos = devices.get(i).pos;
			int now = sourceState(world, pos, type);
			Integer before = lastState.put(pos, now);
			if (before == null || before == now) continue;
			String action;
			Object value;
			switch (type) {
				case SMART_SWITCH -> { action = "toggle"; value = now != 0; }
				case SMART_BUTTON -> { action = "press"; value = true; }
				case DOORBELL -> {
					action = "ring";
					value = true;
					if (now != 0) {
						doorbellTime = world.getTime();
						doorbell = pos;
					}
				}
				case MOTION_SENSOR -> { action = "motion"; value = now != 0; }
				default -> { action = "level"; value = now; }
			}
			if (type != DeviceType.SMART_BUTTON && type != DeviceType.DOORBELL || now != 0) {
				for (WidgetListener l : listeners) {
					try {
						l.onDeviceEvent(i + 1, type.id, action, value);
					} catch (RuntimeException ignored) {
						// a computer that went away
					}
				}
			}
			applyBinding(i, type, now);
		}
	}

	public void cycleRoom(int index) {
		if (index < 0 || index >= devices.size()) return;
		Device d = devices.get(index);
		d.room = nextRoom(d.room);
		changed();
	}

	public void setRoom(int index, int room) {
		if (index < 0 || index >= devices.size() || !roomExists(room)) return;
		devices.get(index).room = room;
		changed();
	}

	/** A custom display name; blank restores the default ("Desk Lamp 2"). */
	public void setName(int index, String name) {
		if (index < 0 || index >= devices.size()) return;
		StringBuilder sb = new StringBuilder();
		if (name != null) {
			for (char ch : name.toCharArray()) {
				if (ch >= 32 && ch != 127 && ch != '\u00A7') sb.append(ch);
			}
		}
		String clean = sb.toString().strip();
		if (clean.length() > MAX_DEVICE_NAME) clean = clean.substring(0, MAX_DEVICE_NAME).strip();
		devices.get(index).name = clean;
		changed();
	}

	@Nullable
	public DeviceType typeAt(int index) {
		if (world == null || index < 0 || index >= devices.size()) return null;
		Device d = devices.get(index);
		return world.isChunkLoaded(d.pos) ? SmartDevices.typeOf(world.getBlockState(d.pos)) : null;
	}

	/** Every device that is still there, numbered per type ("Desk Lamp 2") when there is more than one of a type. */
	public List<Entry> entries() {
		List<Entry> out = new ArrayList<>();
		if (world == null) return out;
		Map<DeviceType, Integer> total = new EnumMap<>(DeviceType.class);
		Map<DeviceType, Integer> seen = new EnumMap<>(DeviceType.class);
		DeviceType[] types = new DeviceType[devices.size()];
		for (int i = 0; i < devices.size(); i++) {
			types[i] = typeAt(i);
			if (types[i] != null) total.merge(types[i], 1, Integer::sum);
		}
		for (int i = 0; i < devices.size(); i++) {
			DeviceType type = types[i];
			if (type == null) continue;
			Device d = devices.get(i);
			int number = total.get(type) > 1 ? seen.merge(type, 1, Integer::sum) : 0;
			BlockState state = world.getBlockState(d.pos);
			out.add(new Entry(i, type, number, d.room, SmartDevices.isOn(world, d.pos, state, type),
				SmartDevices.detail(world, d.pos, type), SmartDevices.extra(world, d.pos, type),
				d.name.isEmpty() && computer(i) != null ? computer(i).widget().label : d.name));
		}
		return out;
	}

	public int devicesOn() {
		int n = 0;
		for (Entry e : entries()) if (e.on() && e.type().kind == DeviceType.Kind.POWER) n++;
		return n;
	}

	/** The first thermostat's room temperature, or -100 if there is none. */
	public int temperature() {
		for (Entry e : entries()) if (e.type() == DeviceType.THERMOSTAT && e.detail() > -100) return e.detail();
		return -100;
	}

	/** Toggles a device (machines are started). @return null if it worked, otherwise a message key */
	@Nullable
	public String toggle(int index) {
		DeviceType type = typeAt(index);
		if (type == null || world == null) return SmartDevices.ERR_GONE;
		Device d = devices.get(index);
		boolean on = SmartDevices.isOn(world, d.pos, world.getBlockState(d.pos), type);
		return SmartDevices.control(world, d.pos, type, !on);
	}

	@Nullable
	public String setPower(int index, boolean on) {
		DeviceType type = typeAt(index);
		if (type == null) return SmartDevices.ERR_GONE;
		return SmartDevices.control(world, devices.get(index).pos, type, on);
	}

	/** Brightness (1 - 4), colour and cycling for smart lights. @return false if the device isn't a smart light */
	public boolean setBrightness(int index, int brightness) {
		DeviceType type = typeAt(index);
		return type != null && type.isSmartLight() && SmartDevices.setBrightness(world, devices.get(index).pos, brightness);
	}

	public boolean setColor(int index, net.minecraft.util.DyeColor color) {
		DeviceType type = typeAt(index);
		return type != null && type.isSmartLight() && SmartDevices.setColor(world, devices.get(index).pos, color);
	}

	public boolean cycleBrightness(int index) {
		DeviceType type = typeAt(index);
		if (type == DeviceType.SMART_DIMMER) return SmartDevices.cycleDimmer(world, devices.get(index).pos);
		return type != null && type.isSmartLight() && SmartDevices.cycleBrightness(world, devices.get(index).pos);
	}

	public boolean cycleColor(int index) {
		DeviceType type = typeAt(index);
		return type != null && type.isSmartLight() && SmartDevices.cycleColor(world, devices.get(index).pos);
	}

	// ---- computer-made widgets ----
	public static final int MAX_WIDGETS = 30;

	/** Widget number DEVICE_WIDGET + i means the computer device that is linked device i. */
	public static final int DEVICE_WIDGET = 1000;

	/** The computer device that is linked device i, or null. */
	@Nullable
	public SmartComputerBlockEntity computer(int index) {
		if (typeAt(index) != DeviceType.SMART_COMPUTER) return null;
		return world.getBlockEntity(devices.get(index).pos) instanceof SmartComputerBlockEntity c ? c : null;
	}

	public List<CustomWidget> widgets() { return widgets; }

	public void addListener(WidgetListener l) { listeners.add(l); }
	public void removeListener(WidgetListener l) { listeners.remove(l); }

	@Nullable
	public CustomWidget widget(String id) {
		for (CustomWidget w : widgets) if (w.id.equals(id)) return w;
		return null;
	}

	@Nullable
	public CustomWidget widgetAt(int index) {
		if (index >= DEVICE_WIDGET) {
			SmartComputerBlockEntity c = computer(index - DEVICE_WIDGET);
			return c == null ? null : c.widget();
		}
		return index >= 0 && index < widgets.size() ? widgets.get(index) : null;
	}

	/**
	 * Adds a widget, or updates its definition if the id exists with the same kind (its state is kept).
	 * @return null if it worked, otherwise a description of what is wrong
	 */
	@Nullable
	public String addWidget(String id, CustomWidget.Kind kind, String label, int room, int min, int max, int step, String unit) {
		if (!CustomWidget.validId(id)) return "Widget ids are 1 to " + CustomWidget.MAX_ID + " letters, digits, _ - or .";
		CustomWidget w = widget(id);
		if (w != null && w.kind != kind) {
			widgets.remove(w);
			w = null;
		}
		if (w == null) {
			if (widgets.size() >= MAX_WIDGETS) return "Too many widgets (max " + MAX_WIDGETS + ")";
			w = new CustomWidget(id, kind);
			widgets.add(w);
			if (kind == CustomWidget.Kind.MEDIA) w.value = 50;
		}
		w.label = CustomWidget.clean(label, CustomWidget.MAX_LABEL);
		if (w.label.isEmpty()) w.label = id.length() > CustomWidget.MAX_LABEL ? id.substring(0, CustomWidget.MAX_LABEL) : id;
		w.room = roomExists(room) ? room : 0;
		if (kind == CustomWidget.Kind.SLIDER) {
			w.min = Math.max(-CustomWidget.LIMIT, Math.min(CustomWidget.LIMIT, min));
			w.max = Math.max(w.min + 1, Math.min(CustomWidget.LIMIT, max));
			w.step = Math.max(1, Math.min(w.max - w.min, step));
			w.unit = CustomWidget.clean(unit, CustomWidget.MAX_UNIT);
			w.clampValue();
		} else if (kind == CustomWidget.Kind.MEDIA) {
			w.min = 0;
			w.max = 100;
			w.step = 10;
		}
		changed();
		return null;
	}

	public boolean removeWidget(String id) {
		CustomWidget w = widget(id);
		if (w == null) return false;
		widgets.remove(w);
		changed();
		return true;
	}

	public void clearWidgets() {
		widgets.clear();
		changed();
	}

	public void setWidgetOn(CustomWidget w, boolean on) { w.on = on; changed(); }

	public void setWidgetValue(CustomWidget w, int value) {
		w.value = Math.max(w.min, Math.min(w.max, value));
		changed();
	}

	public void setWidgetText(CustomWidget w, String title, String artist) {
		w.title = CustomWidget.clean(title, CustomWidget.MAX_TEXT);
		w.artist = CustomWidget.clean(artist, CustomWidget.MAX_TEXT);
		changed();
	}

	public void setWidgetLabel(CustomWidget w, String label) {
		String clean = CustomWidget.clean(label, CustomWidget.MAX_LABEL);
		if (!clean.isEmpty()) w.label = clean;
		changed();
	}

	public void setWidgetRoom(CustomWidget w, int room) {
		if (roomExists(room)) w.room = room;
		changed();
	}

	private void fire(CustomWidget w, String action, Object value) {
		for (WidgetListener l : listeners) {
			try {
				l.onWidgetEvent(w.id, action, value);
			} catch (RuntimeException ignored) {
				// a computer that went away
			}
		}
	}

	public static final int A_PRIMARY = CustomWidget.A_PRIMARY;

	/** A player used a control of widget k on a HomeView. Applies what the widget itself does and tells the computers. */
	public boolean widgetAction(int k, int action) {
		if (k >= DEVICE_WIDGET) {
			SmartComputerBlockEntity c = computer(k - DEVICE_WIDGET);
			return c != null && c.use(action);
		}
		CustomWidget w = widgetAt(k);
		CustomWidget.Used used = w == null ? null : w.use(action);
		if (used == null) return false;
		changed();
		fire(w, used.action(), used.value());
		return true;
	}

	/** The slider bar was clicked: pos 0 - 20 along it. */
	public boolean widgetSet(int k, int pos) {
		if (k >= DEVICE_WIDGET) {
			SmartComputerBlockEntity c = computer(k - DEVICE_WIDGET);
			return c != null && c.slide(pos);
		}
		CustomWidget w = widgetAt(k);
		CustomWidget.Used used = w == null ? null : w.slide(pos);
		if (used == null) return false;
		changed();
		fire(w, used.action(), used.value());
		return true;
	}

	// ---- thermostats ----
	@Nullable
	private ThermostatBlockEntity thermostat(int index) {
		if (typeAt(index) != DeviceType.THERMOSTAT) return null;
		return world.getBlockEntity(devices.get(index).pos) instanceof ThermostatBlockEntity t ? t : null;
	}

	/** Moves a thermostat's target temperature by delta degrees (clamped). */
	public boolean adjustTarget(int index, int delta) {
		ThermostatBlockEntity t = thermostat(index);
		if (t == null) return false;
		t.setTarget(t.getTarget() + delta);
		return true;
	}

	public boolean setTarget(int index, int celsius) {
		ThermostatBlockEntity t = thermostat(index);
		if (t == null) return false;
		t.setTarget(celsius);
		return true;
	}

	public boolean setThermostatMode(int index, com.ccfurniture.climate.Climate.Mode mode) {
		ThermostatBlockEntity t = thermostat(index);
		if (t == null) return false;
		t.setMode(mode);
		return true;
	}

	public void runScene(Scene scene) {
		if (world == null) return;
		for (int i = 0; i < devices.size(); i++) {
			DeviceType type = typeAt(i);
			if (type == null) continue;
			BlockPos p = devices.get(i).pos;
			// switches and the like are not part of scenes, and a scene must not blind the cameras
			if (type.isSource() || type == DeviceType.SMART_CAMERA) continue;
			switch (scene) {
				case ALL_OFF -> {
					if (type.kind == DeviceType.Kind.POWER && type != DeviceType.BLINDS) SmartDevices.control(world, p, type, false);
				}
				case MORNING -> {
					if (type == DeviceType.BLINDS) SmartDevices.control(world, p, type, true);
					else if (type.isLight()) SmartDevices.control(world, p, type, false);
				}
				case NIGHT -> {
					if (type == DeviceType.BLINDS) SmartDevices.control(world, p, type, false);
					else if (type.kind == DeviceType.Kind.POWER) SmartDevices.control(world, p, type, false);
				}
			}
			// leaving or going to bed also locks up
			if (scene != Scene.MORNING && type == DeviceType.LOCKED_SMART_DOOR) setLocked(i, true);
		}
	}

	// ---- automations ----
	public static void tick(net.minecraft.world.World world, BlockPos pos, BlockState state, SmartHomeServerBlockEntity be) {
		long time = world.getTime();
		if (time % 4 == 0) {
			be.followCircuits();
			be.followDoors();
			be.pollSources();
		}
		if (time % 20 != 0) return;
		long day = world.getTimeOfDay() / 24000L;
		long tod = world.getTimeOfDay() % 24000L;
		if (be.autoMorning && tod < 1200 && be.lastMorningDay != day) {
			be.lastMorningDay = day;
			be.runScene(Scene.MORNING);
			be.markDirty();
		}
		if (be.autoNight && tod >= 13000 && tod < 14200 && be.lastNightDay != day) {
			be.lastNightDay = day;
			be.runScene(Scene.NIGHT);
			be.markDirty();
		}
		if (time % 200 == 0) {
			// devices that were removed from the world drop off the list
			boolean removed = be.devices.removeIf(d -> world.isChunkLoaded(d.pos) && SmartDevices.typeOf(world.getBlockState(d.pos)) == null);
			if (removed) {
				be.purgeTargets();
				be.changed();
			}
		}
	}

	private void changed() {
		markDirty();
		sync();
	}

	private void sync() {
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	// ---- GUI ----
	public void openSettings(ServerPlayerEntity player) {
		SmartHomeServerBlockEntity server = this;
		Platform.openMenu(player, new ModMenuFactory() {
			@Override
			public Text getDisplayName() { return Text.translatable("container.cc_furniture.smarthome_server"); }

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return new SmartHomeServerScreenHandler(syncId, inventory, server);
			}

			@Override
			public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {
				buf.writeString(homeName(), MAX_NAME + 8);
			}
		});
	}

	// ---- saving ----
	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (owner != null) nbt.putUuid("Owner", owner);
		nbt.putString("OwnerName", ownerName);
		nbt.putBoolean("Guests", guests);
		nbt.putBoolean("AutoMorning", autoMorning);
		nbt.putBoolean("AutoNight", autoNight);
		nbt.putLong("LastMorning", lastMorningDay);
		nbt.putLong("LastNight", lastNightDay);
		NbtList list = new NbtList();
		for (Device d : devices) {
			NbtCompound e = new NbtCompound();
			e.putLong("Pos", d.pos.asLong());
			e.putInt("Room", d.room);
			if (!d.name.isEmpty()) e.putString("Name", d.name);
			if (d.targetDevice != null) e.putLong("TargetDevice", d.targetDevice.asLong());
			if (d.circuit != 0) e.putInt("Circuit", d.circuit);
			list.add(e);
		}
		nbt.put("Devices", list);
		NbtCompound rooms = new NbtCompound();
		for (int r = 1; r < ROOMS; r++) if (!roomName(r).isEmpty()) rooms.putString(String.valueOf(r), roomName(r));
		nbt.put("RoomNames", rooms);
		NbtList wl = new NbtList();
		for (CustomWidget w : widgets) {
			NbtCompound e = new NbtCompound();
			e.putString("Id", w.id);
			e.putInt("Kind", w.kind.ordinal());
			e.putString("Label", w.label);
			e.putInt("Room", w.room);
			e.putBoolean("On", w.on);
			e.putInt("Value", w.value);
			e.putInt("Min", w.min);
			e.putInt("Max", w.max);
			e.putInt("Step", w.step);
			e.putString("Unit", w.unit);
			e.putString("Title", w.title);
			e.putString("Artist", w.artist);
			wl.add(e);
		}
		nbt.put("Widgets", wl);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
		ownerName = nbt.getString("OwnerName");
		guests = !nbt.contains("Guests") || nbt.getBoolean("Guests");
		autoMorning = nbt.getBoolean("AutoMorning");
		autoNight = nbt.getBoolean("AutoNight");
		lastMorningDay = nbt.contains("LastMorning") ? nbt.getLong("LastMorning") : -1;
		lastNightDay = nbt.contains("LastNight") ? nbt.getLong("LastNight") : -1;
		NbtCompound rooms = nbt.getCompound("RoomNames");
		for (int r = 1; r < ROOMS; r++) roomNames[r] = CustomWidget.clean(rooms.getString(String.valueOf(r)), MAX_DEVICE_NAME);
		devices.clear();
		for (NbtElement el : nbt.getList("Devices", NbtElement.COMPOUND_TYPE)) {
			NbtCompound e = (NbtCompound) el;
			Device d = new Device(BlockPos.fromLong(e.getLong("Pos")), roomExists(e.getInt("Room")) ? e.getInt("Room") : 0);
			d.name = e.getString("Name");
			d.targetDevice = e.contains("TargetDevice") ? BlockPos.fromLong(e.getLong("TargetDevice")) : null;
			d.circuit = e.getInt("Circuit");
			devices.add(d);
		}
		widgets.clear();
		for (NbtElement el : nbt.getList("Widgets", NbtElement.COMPOUND_TYPE)) {
			NbtCompound e = (NbtCompound) el;
			CustomWidget.Kind[] kinds = CustomWidget.Kind.values();
			if (e.getInt("Kind") < 0 || e.getInt("Kind") >= kinds.length || !CustomWidget.validId(e.getString("Id"))) continue;
			CustomWidget w = new CustomWidget(e.getString("Id"), kinds[e.getInt("Kind")]);
			w.label = e.getString("Label");
			w.room = roomExists(e.getInt("Room")) ? e.getInt("Room") : 0;
			w.on = e.getBoolean("On");
			w.min = e.getInt("Min");
			w.max = Math.max(w.min + 1, e.getInt("Max"));
			w.step = Math.max(1, e.getInt("Step"));
			w.value = e.getInt("Value");
			w.clampValue();
			w.unit = e.getString("Unit");
			w.title = e.getString("Title");
			w.artist = e.getString("Artist");
			widgets.add(w);
		}
	}

	/** Clients only need the owner (for the breaking check). */
	@Override
	protected NbtCompound initialData() {
		NbtCompound nbt = new NbtCompound();
		if (owner != null) nbt.putUuid("Owner", owner);
		return nbt;
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
