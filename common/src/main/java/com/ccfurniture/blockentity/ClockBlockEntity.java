package com.ccfurniture.blockentity;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.util.ClockTime;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.time.Instant;
import java.time.ZoneId;

/**
 * Base of every block that shows a clock (the alarm clock and the kitchen hood). Stores the clock's two settings. The client draws the time, so it needs them (plus, for server time, the
 * server's time zone and the difference between the server's and its own real-world clock).
 */
public class ClockBlockEntity extends ModBlockEntity {
	private boolean serverTime;
	private boolean twentyFourHour;

	/** Server's offset from UTC in seconds, sent so a client in another time zone shows the server's local time. */
	private int zoneOffsetSeconds;
	/** Server real time minus this machine's real time when the last update arrived (client side only). */
	private long clockDelta;

	public ClockBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public boolean isServerTime() { return serverTime; }
	public boolean isTwentyFourHour() { return twentyFourHour; }

	public void setServerTime(boolean value) {
		serverTime = value;
		changed();
	}

	public void setTwentyFourHour(boolean value) {
		twentyFourHour = value;
		changed();
	}

	/** Opens the settings GUI for a player (server side). */
	public void openSettings(PlayerEntity player, Text title) {
		ClockBlockEntity clock = this;
		Platform.openMenu(player, new ModMenuFactory() {
			@Override
			public Text getDisplayName() { return title; }

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return new com.ccfurniture.screen.AlarmClockScreenHandler(syncId, inventory, clock);
			}

			@Override
			public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {}
		});
	}

	/** Minutes since midnight to show, as seen from the client. */
	public int minuteOfDay(World world) {
		if (serverTime) {
			return ClockTime.fromEpochMillis(System.currentTimeMillis() + clockDelta + zoneOffsetSeconds * 1000L);
		}
		return ClockTime.fromGameTicks(world.getTimeOfDay());
	}

	/** Refreshes the time zone now and then (daylight saving) and the clock difference. */
	public static void tick(World world, BlockPos pos, BlockState state, ClockBlockEntity be) {
		if (world.getTime() % 6000 == (pos.hashCode() & 0x7FFFFFFF) % 6000) be.changed();
	}

	private void changed() {
		markDirty();
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		nbt.putBoolean("ServerTime", serverTime);
		nbt.putBoolean("TwentyFour", twentyFourHour);
		long now = System.currentTimeMillis();
		nbt.putLong("Epoch", now);
		nbt.putInt("ZoneOffset", ZoneId.systemDefault().getRules().getOffset(Instant.ofEpochMilli(now)).getTotalSeconds());
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		serverTime = nbt.getBoolean("ServerTime");
		twentyFourHour = nbt.getBoolean("TwentyFour");
		zoneOffsetSeconds = nbt.getInt("ZoneOffset");
		clockDelta = nbt.contains("Epoch") ? nbt.getLong("Epoch") - System.currentTimeMillis() : 0L;
	}

	@Override
	protected NbtCompound initialData() { return fullData(); }

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}
}
