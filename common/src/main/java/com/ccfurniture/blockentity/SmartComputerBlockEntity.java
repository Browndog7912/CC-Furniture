package com.ccfurniture.blockentity;

import com.ccfurniture.smarthome.CustomWidget;
import com.ccfurniture.smarthome.WidgetListener;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** What the computer made of this device: a switch, button, slider or media control, and its icon. */
public class SmartComputerBlockEntity extends ModBlockEntity {
	private static final String DEFAULT_LABEL = "Computer";

	private CustomWidget widget = fresh(CustomWidget.Kind.SWITCH);
	/** The item id of the icon, or "" for the block itself. */
	private String icon = "";
	private final java.util.Set<WidgetListener> listeners = new java.util.concurrent.CopyOnWriteArraySet<>();

	public SmartComputerBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.SMART_COMPUTER, pos, state);
	}

	private static CustomWidget fresh(CustomWidget.Kind kind) {
		CustomWidget w = new CustomWidget("device", kind);
		w.label = DEFAULT_LABEL;
		if (kind == CustomWidget.Kind.MEDIA) w.value = 50;
		return w;
	}

	public CustomWidget widget() { return widget; }

	/** Changes what kind of device this is. The state is kept if the kind stays the same. */
	public void define(CustomWidget.Kind kind, String label, int min, int max, int step, String unit) {
		if (widget.kind != kind) widget = fresh(kind);
		setLabel(label);
		if (kind == CustomWidget.Kind.SLIDER) {
			widget.min = Math.max(-CustomWidget.LIMIT, Math.min(CustomWidget.LIMIT, min));
			widget.max = Math.max(widget.min + 1, Math.min(CustomWidget.LIMIT, max));
			widget.step = Math.max(1, Math.min(widget.max - widget.min, step));
			widget.unit = CustomWidget.clean(unit, CustomWidget.MAX_UNIT);
			widget.clampValue();
		} else if (kind == CustomWidget.Kind.MEDIA) {
			widget.min = 0;
			widget.max = 100;
			widget.step = 10;
		}
		markDirty();
	}

	public void setLabel(String label) {
		String clean = CustomWidget.clean(label, CustomWidget.MAX_LABEL);
		widget.label = clean.isEmpty() ? DEFAULT_LABEL : clean;
		markDirty();
	}

	public String icon() { return icon; }

	public Item iconItem() {
		Identifier id = Identifier.tryParse(icon);
		Item item = id == null || icon.isEmpty() ? Items.AIR : Registries.ITEM.get(id);
		return item == Items.AIR ? getCachedState().getBlock().asItem() : item;
	}

	public void setIcon(String itemId) {
		icon = itemId;
		markDirty();
	}

	/** On (switch) or playing (media). Buttons and sliders are never "on". */
	public boolean isOn() {
		return widget.on && (widget.kind == CustomWidget.Kind.SWITCH || widget.kind == CustomWidget.Kind.MEDIA);
	}

	/**
	 * Switched by the smart home (a scene, rule or the server). A button is pressed by "on".
	 * @return false for a slider, which can't be switched
	 */
	public boolean setPower(boolean on) {
		switch (widget.kind) {
			case SLIDER -> { return false; }
			case BUTTON -> { if (on) use(CustomWidget.A_PRIMARY); }
			default -> { if (widget.on != on) use(CustomWidget.A_PRIMARY); }
		}
		return true;
	}

	public boolean use(int button) { return tell(widget.use(button)); }

	public boolean slide(int pos) { return tell(widget.slide(pos)); }

	private boolean tell(CustomWidget.Used used) {
		if (used == null) return false;
		markDirty();
		for (WidgetListener l : listeners) {
			try {
				l.onWidgetEvent(widget.id, used.action(), used.value());
			} catch (RuntimeException ignored) {
				// a computer that went away
			}
		}
		return true;
	}

	public void addListener(WidgetListener l) { listeners.add(l); }
	public void removeListener(WidgetListener l) { listeners.remove(l); }

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putInt("Kind", widget.kind.ordinal());
		nbt.putString("Label", widget.label);
		nbt.putBoolean("On", widget.on);
		nbt.putInt("Value", widget.value);
		nbt.putInt("Min", widget.min);
		nbt.putInt("Max", widget.max);
		nbt.putInt("Step", widget.step);
		nbt.putString("Unit", widget.unit);
		nbt.putString("Title", widget.title);
		nbt.putString("Artist", widget.artist);
		nbt.putString("Icon", icon);
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		CustomWidget.Kind[] kinds = CustomWidget.Kind.values();
		widget = fresh(kinds[Math.max(0, Math.min(kinds.length - 1, nbt.getInt("Kind")))]);
		if (nbt.contains("Label")) {
			widget.label = nbt.getString("Label");
			widget.on = nbt.getBoolean("On");
			widget.min = nbt.getInt("Min");
			widget.max = Math.max(widget.min + 1, nbt.getInt("Max"));
			widget.step = Math.max(1, nbt.getInt("Step"));
			widget.value = nbt.getInt("Value");
			widget.clampValue();
			widget.unit = nbt.getString("Unit");
			widget.title = nbt.getString("Title");
			widget.artist = nbt.getString("Artist");
		}
		icon = nbt.getString("Icon");
	}
}
