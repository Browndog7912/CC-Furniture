package com.ccfurniture.compat;

import com.ccfurniture.blockentity.SmartComputerBlockEntity;
import com.ccfurniture.smarthome.CustomWidget;
import com.ccfurniture.smarthome.WidgetListener;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Peripheral type "smart_peripheral": the computer is a smart home device.
 * Event "smart_peripheral" (name, action, value): toggle (new state), press, value (number), playpause (playing),
 * previous, next, volume (0 - 100).
 */
public class SmartComputerPeripheral implements IPeripheral {
	private final SmartComputerBlockEntity be;
	private final Map<IComputerAccess, WidgetListener> listeners = new ConcurrentHashMap<>();

	public SmartComputerPeripheral(SmartComputerBlockEntity be) { this.be = be; }

	@Override
	public String getType() { return "smart_peripheral"; }

	@Override
	public void attach(IComputerAccess computer) {
		WidgetListener listener = (id, action, value) -> computer.queueEvent("smart_peripheral", computer.getAttachmentName(), action, value);
		listeners.put(computer, listener);
		be.addListener(listener);
	}

	@Override
	public void detach(IComputerAccess computer) {
		WidgetListener listener = listeners.remove(computer);
		if (listener != null) be.removeListener(listener);
	}

	/** An on / off switch. It starts off unless state is given. */
	@LuaFunction(mainThread = true)
	public final void makeSwitch(String label, Optional<Boolean> state) {
		be.define(CustomWidget.Kind.SWITCH, label, 0, 1, 1, "");
		state.ifPresent(on -> {
			be.widget().on = on;
			be.markDirty();
		});
	}

	@LuaFunction(mainThread = true)
	public final void makeButton(String label) {
		be.define(CustomWidget.Kind.BUTTON, label, 0, 1, 1, "");
	}

	/** A number between min and max moved in steps (default 1); unit is up to 4 characters such as "%". */
	@LuaFunction(mainThread = true)
	public final void makeSlider(String label, int min, int max, Optional<Integer> step, Optional<String> unit) throws LuaException {
		if (max <= min) throw new LuaException("max must be greater than min");
		be.define(CustomWidget.Kind.SLIDER, label, min, max, step.orElse(1), unit.orElse(""));
	}

	/** Play / pause, previous, next and volume. */
	@LuaFunction(mainThread = true)
	public final void makeMedia(String label) {
		be.define(CustomWidget.Kind.MEDIA, label, 0, 100, 10, "");
	}

	/** Any item or block, such as "minecraft:diamond" or "minecraft:furnace". */
	@LuaFunction(mainThread = true)
	public final void setIcon(String name) throws LuaException {
		Identifier id = Identifier.tryParse(name);
		if (id == null) throw new LuaException("Not an item or block name: " + name);
		var item = Registries.ITEM.get(id);
		if (item == Items.AIR) item = Registries.BLOCK.get(id).asItem();     // a block whose item has another name
		if (item == Items.AIR) throw new LuaException("Unknown item or block: " + name);
		be.setIcon(Registries.ITEM.getId(item).toString());
	}

	@LuaFunction(mainThread = true)
	public final void setLabel(String label) { be.setLabel(label); }

	/** Switch: on / off. Media: playing / paused. Setting it does not fire an event. */
	@LuaFunction(mainThread = true)
	public final void setState(boolean on) throws LuaException {
		require(CustomWidget.Kind.SWITCH, CustomWidget.Kind.MEDIA).on = on;
		be.markDirty();
	}

	/** Slider: its value. Media: the volume (0 - 100). */
	@LuaFunction(mainThread = true)
	public final void setValue(int value) throws LuaException {
		CustomWidget w = require(CustomWidget.Kind.SLIDER, CustomWidget.Kind.MEDIA);
		w.value = value;
		w.clampValue();
		be.markDirty();
	}

	/** Media only: a table with any of title, artist, playing (boolean) and volume (0 - 100). */
	@LuaFunction(mainThread = true)
	public final void setMedia(Map<?, ?> info) throws LuaException {
		CustomWidget w = require(CustomWidget.Kind.MEDIA);
		Object title = info.get("title"), artist = info.get("artist"), playing = info.get("playing"), volume = info.get("volume");
		if (title != null) w.title = CustomWidget.clean(title.toString(), CustomWidget.MAX_TEXT);
		if (artist != null) w.artist = CustomWidget.clean(artist.toString(), CustomWidget.MAX_TEXT);
		if (playing instanceof Boolean b) w.on = b;
		if (volume instanceof Number n) w.value = (int) Math.round(n.doubleValue());
		w.clampValue();
		be.markDirty();
	}

	/** {kind, label, icon, on, value, min, max, step, unit, title, artist} */
	@LuaFunction(mainThread = true)
	public final Map<String, Object> getDevice() {
		CustomWidget w = be.widget();
		Map<String, Object> info = new HashMap<>();
		info.put("kind", w.kind.id());
		info.put("label", w.label);
		info.put("icon", Registries.ITEM.getId(be.iconItem()).toString());
		info.put("on", w.on);
		info.put("value", w.value);
		info.put("min", w.min);
		info.put("max", w.max);
		info.put("step", w.step);
		info.put("unit", w.unit);
		info.put("title", w.title);
		info.put("artist", w.artist);
		return info;
	}

	private CustomWidget require(CustomWidget.Kind... kinds) throws LuaException {
		CustomWidget w = be.widget();
		for (CustomWidget.Kind k : kinds) if (w.kind == k) return w;
		throw new LuaException("This device is a " + w.kind.id());
	}

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof SmartComputerPeripheral p && p.be == be;
	}

	@Nullable
	@Override
	public Object getTarget() { return be; }
}
