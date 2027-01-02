package com.ccfurniture.blockentity;

import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.screen.HomeViewScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import com.ccfurniture.smarthome.Wallpapers;
import com.ccfurniture.util.ClockTime;
import com.ccfurniture.util.HomeApps;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.ZoneId;

/** A home view (wall or stand): a touch screen for the smart home server it is linked to. */
public class HomeViewBlockEntity extends ModBlockEntity implements ModMenuFactory {
	@Nullable
	private BlockPos server;
	/** Settings of this view (the settings menu on its screen). */
	private boolean serverTime;
	private boolean twentyFourHour;
	private int wallpaper;
	private boolean showClock = true;
	private boolean showWeather = true;
	/** The tile order of this view: tile keys ("clock", "weather", "d" + device position, "w" + widget id). */
	private final java.util.List<String> order = new java.util.ArrayList<>();

	/** Tiles this view's player chose to hide (true) or show (false); tiles not listed use their default. */
	private final java.util.Map<String, Boolean> visibility = new java.util.HashMap<>();

	/** The screen face, timer, alarm and notes. */
	private final HomeApps apps = new HomeApps();

	/** Server's offset from UTC in seconds, so a client in another time zone shows the server's local time. */
	private int zoneOffsetSeconds;
	/** Server real time minus this machine's real time when the last update arrived (client side only). */
	private long clockDelta;

	public HomeViewBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HOME_VIEW, pos, state);
	}

	public boolean isLinked() { return server != null; }
	@Nullable
	public BlockPos getServerPos() { return server; }

	@Nullable
	public SmartHomeServerBlockEntity server() {
		if (server == null || world == null || !world.isChunkLoaded(server)) return null;
		return world.getBlockEntity(server) instanceof SmartHomeServerBlockEntity s ? s : null;
	}

	public boolean isServerTime() { return serverTime; }
	public boolean isTwentyFourHour() { return twentyFourHour; }
	public int getWallpaper() { return wallpaper; }

	public boolean showsClock() { return showClock; }
	public boolean showsWeather() { return showWeather; }
	public void setShowClock(boolean value) { showClock = value; changed(); }
	public void setShowWeather(boolean value) { showWeather = value; changed(); }

	public java.util.List<String> order() { return order; }

	public void setOrder(java.util.List<String> keys) {
		order.clear();
		for (String k : keys) if (order.size() < 200) order.add(k);
		changed();
	}

	/** @param byDefault whether this kind of tile is hidden until somebody shows it */
	public boolean isHidden(String key, boolean byDefault) { return visibility.getOrDefault(key, byDefault); }

	public void setHidden(String key, boolean hidden, boolean byDefault) {
		if (hidden == byDefault) visibility.remove(key);
		else if (visibility.size() < 200 || visibility.containsKey(key)) visibility.put(key, hidden);
		changed();
	}

	public void setServerTime(boolean value) {
		serverTime = value;
		apps.forgetMinute();
		changed();
	}

	public HomeApps apps() { return apps; }

	/** Call after changing something in {@link #apps()}. */
	public void appsChanged() { changed(); }

	/** Runs the timer and the alarm (server side), whether or not anybody has the screen open. */
	public static void tick(World world, BlockPos pos, BlockState state, HomeViewBlockEntity view) {
		long now = world.getTime();
		// ding dong on every HomeView of the home whose doorbell rang
		SmartHomeServerBlockEntity home = view.server();
		if (home != null) {
			long since = now - home.doorbellTime();
			if (since == 3 || since == 15) {
				world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.BLOCKS, 1.0f, since == 3 ? 1.2f : 0.9f);
			}
		}
		int minute = view.serverTime ? ClockTime.serverMinute() : ClockTime.fromGameTicks(world.getTimeOfDay());
		if (view.apps.tick(now, minute)) view.changed();
		if (view.apps.ringing != HomeApps.RING_NONE && now % 20 < 9 && now % 4 == 0) {
			float pitch = view.apps.ringing == HomeApps.RING_ALARM ? 1.6f : 1.2f;
			world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 1.0f, pitch);
		}
	}
	public void setTwentyFourHour(boolean value) { twentyFourHour = value; changed(); }

	public void setWallpaper(int value) {
		wallpaper = Math.max(0, Math.min(Wallpapers.COUNT - 1, value));
		changed();
	}

	/** Minutes since midnight to show, as seen from the client. */
	public int minuteOfDay(World world) {
		if (serverTime) {
			return ClockTime.fromEpochMillis(System.currentTimeMillis() + clockDelta + zoneOffsetSeconds * 1000L);
		}
		return ClockTime.fromGameTicks(world.getTimeOfDay());
	}

	public void link(BlockPos serverPos) {
		server = serverPos.toImmutable();
		changed();
	}

	public void unlink() {
		server = null;
		changed();
	}

	private void changed() {
		markDirty();
		if (world != null && !world.isClient) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
	}

	@Override
	public Text getDisplayName() { return Text.translatable("container.cc_furniture.home_view"); }

	@Override
	public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity player) {
		return new HomeViewScreenHandler(syncId, inventory, this);
	}

	@Override
	public void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf) {
		SmartHomeServerBlockEntity s = server();
		buf.writeString(s == null ? "" : s.homeName(), SmartHomeServerBlockEntity.MAX_NAME + 8);
	}

	@Override
	protected void writeData(NbtCompound nbt) {
		super.writeData(nbt);
		if (server != null) nbt.putLong("Server", server.asLong());
		nbt.putBoolean("ServerTime", serverTime);
		nbt.putBoolean("TwentyFour", twentyFourHour);
		nbt.putInt("Wallpaper", wallpaper);
		nbt.putBoolean("ShowClock", showClock);
		nbt.putBoolean("ShowWeather", showWeather);
		net.minecraft.nbt.NbtList ol = new net.minecraft.nbt.NbtList();
		for (String k : order) ol.add(net.minecraft.nbt.NbtString.of(k));
		nbt.put("Order", ol);
		NbtCompound vis = new NbtCompound();
		visibility.forEach(vis::putBoolean);
		nbt.put("Visibility", vis);
		nbt.putInt("Face", apps.face);
		nbt.putInt("TimerSet", apps.timerSet);
		nbt.putInt("TimerState", apps.timerState);
		nbt.putLong("TimerEnd", apps.timerEnd);
		nbt.putLong("TimerLeft", apps.timerLeft);
		nbt.putInt("Alarm", apps.alarmMinute);
		nbt.putBoolean("AlarmOn", apps.alarmOn);
		nbt.putInt("Ringing", apps.ringing);
		nbt.putLong("RingUntil", apps.ringUntil);
		for (int i = 0; i < HomeApps.NOTES; i++) nbt.putString("Note" + i, apps.notes[i]);
		long now = System.currentTimeMillis();
		nbt.putLong("Epoch", now);
		nbt.putInt("ZoneOffset", ZoneId.systemDefault().getRules().getOffset(Instant.ofEpochMilli(now)).getTotalSeconds());
	}

	@Override
	public void readData(NbtCompound nbt) {
		super.readData(nbt);
		server = nbt.contains("Server") ? BlockPos.fromLong(nbt.getLong("Server")) : null;
		serverTime = nbt.getBoolean("ServerTime");
		twentyFourHour = nbt.getBoolean("TwentyFour");
		wallpaper = Math.max(0, Math.min(Wallpapers.COUNT - 1, nbt.getInt("Wallpaper")));
		order.clear();
		for (net.minecraft.nbt.NbtElement el : nbt.getList("Order", net.minecraft.nbt.NbtElement.STRING_TYPE)) order.add(el.asString());
		visibility.clear();
		NbtCompound vis = nbt.getCompound("Visibility");
		for (String k : vis.getKeys()) visibility.put(k, vis.getBoolean(k));
		showClock = !nbt.contains("ShowClock") || nbt.getBoolean("ShowClock");
		showWeather = !nbt.contains("ShowWeather") || nbt.getBoolean("ShowWeather");
		apps.face = nbt.getInt("Face");
		apps.timerSet = nbt.contains("TimerSet") ? nbt.getInt("TimerSet") : 300;
		apps.timerState = nbt.getInt("TimerState");
		apps.timerEnd = nbt.getLong("TimerEnd");
		apps.timerLeft = nbt.getLong("TimerLeft");
		apps.alarmMinute = nbt.contains("Alarm") ? nbt.getInt("Alarm") : 7 * 60;
		apps.alarmOn = nbt.getBoolean("AlarmOn");
		apps.ringing = nbt.getInt("Ringing");
		apps.ringUntil = nbt.getLong("RingUntil");
		for (int i = 0; i < HomeApps.NOTES; i++) apps.notes[i] = HomeApps.cleanNote(nbt.getString("Note" + i));
		apps.sanitize();
		zoneOffsetSeconds = nbt.getInt("ZoneOffset");
		clockDelta = nbt.contains("Epoch") ? nbt.getLong("Epoch") - System.currentTimeMillis() : 0L;
	}

	@Override
	protected NbtCompound initialData() { return fullData(); }

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
