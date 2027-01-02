package com.ccfurniture.screen;

import com.ccfurniture.blockentity.ThermostatBlockEntity;
import com.ccfurniture.climate.Climate;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import org.jetbrains.annotations.Nullable;

/** Thermostat GUI with no slots. Button ids: 0 lower, 1 raise, 2 + mode ordinal sets that mode. */
public class ThermostatScreenHandler extends ScreenHandler {
	public static final int LOWER = 0;
	public static final int RAISE = 1;
	public static final int MODE_BASE = 2;

	@Nullable
	private final ThermostatBlockEntity be;
	/** room temperature, target, mode ordinal, linked units */
	private final PropertyDelegate values;

	/** Client side. */
	public ThermostatScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, inventory, (ThermostatBlockEntity) null);
	}

	public ThermostatScreenHandler(int syncId, PlayerInventory inventory, @Nullable ThermostatBlockEntity be) {
		super(ModScreenHandlers.THERMOSTAT, syncId);
		this.be = be;
		this.values = be == null ? new ArrayPropertyDelegate(4) : new PropertyDelegate() {
			@Override
			public int get(int i) {
				return switch (i) {
					case 0 -> be.getRoomCelsius();
					case 1 -> be.getTarget();
					case 2 -> be.getMode().ordinal();
					default -> be.getUnitCount();
				};
			}

			@Override
			public void set(int i, int value) {}

			@Override
			public int size() { return 4; }
		};
		addProperties(values);
	}

	public int getRoom() { return values.get(0); }
	public int getTarget() { return values.get(1); }
	public int getUnits() { return values.get(3); }

	public Climate.Mode getMode() {
		Climate.Mode[] all = Climate.Mode.values();
		return all[Math.max(0, Math.min(all.length - 1, values.get(2)))];
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (be == null || !canUse(player)) return false;
		if (id == LOWER) be.setTarget(be.getTarget() - 1);
		else if (id == RAISE) be.setTarget(be.getTarget() + 1);
		else if (id >= MODE_BASE && id < MODE_BASE + Climate.Mode.values().length) {
			be.setMode(Climate.Mode.values()[id - MODE_BASE]);
		} else return false;
		sendContentUpdates();
		return true;
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int slot) { return ItemStack.EMPTY; }

	@Override
	public boolean canUse(PlayerEntity player) {
		return be == null || (!be.isRemoved() && player.squaredDistanceTo(
			be.getPos().getX() + 0.5, be.getPos().getY() + 0.5, be.getPos().getZ() + 0.5) <= 64.0);
	}
}
