package com.ccfurniture.screen;

import com.ccfurniture.blockentity.ClockBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import org.jetbrains.annotations.Nullable;

/** Settings GUI with no slots. The buttons send one of the BUTTON_* ids. */
public class AlarmClockScreenHandler extends ScreenHandler {
	public static final int BUTTON_GAME_TIME = 0;
	public static final int BUTTON_SERVER_TIME = 1;
	public static final int BUTTON_12_HOUR = 2;
	public static final int BUTTON_24_HOUR = 3;

	private final PropertyDelegate settings;
	@Nullable
	private final ClockBlockEntity be;

	/** Client side. */
	public AlarmClockScreenHandler(int syncId, PlayerInventory inventory, PacketByteBuf buf) {
		this(syncId, inventory, (ClockBlockEntity) null);
	}

	public AlarmClockScreenHandler(int syncId, PlayerInventory inventory, @Nullable ClockBlockEntity be) {
		super(ModScreenHandlers.ALARM_CLOCK, syncId);
		this.be = be;
		this.settings = be == null ? new ArrayPropertyDelegate(2) : new PropertyDelegate() {
			@Override
			public int get(int index) {
				return (index == 0 ? be.isServerTime() : be.isTwentyFourHour()) ? 1 : 0;
			}

			@Override
			public void set(int index, int value) {}

			@Override
			public int size() { return 2; }
		};
		addProperties(settings);
	}

	public boolean isServerTime() { return settings.get(0) == 1; }
	public boolean isTwentyFourHour() { return settings.get(1) == 1; }

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (be == null) return false;
		switch (id) {
			case BUTTON_GAME_TIME -> be.setServerTime(false);
			case BUTTON_SERVER_TIME -> be.setServerTime(true);
			case BUTTON_12_HOUR -> be.setTwentyFourHour(false);
			case BUTTON_24_HOUR -> be.setTwentyFourHour(true);
			default -> { return false; }
		}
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
