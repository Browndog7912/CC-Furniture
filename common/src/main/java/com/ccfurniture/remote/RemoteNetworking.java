package com.ccfurniture.remote;

import com.ccfurniture.util.Compat;
import com.ccfurniture.platform.Net;
import com.ccfurniture.platform.Platform;
import com.ccfurniture.CCFurniture;
import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.block.SmartHomeServerBlock;
import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.climate.Climate;
import com.ccfurniture.smarthome.CameraNetworking;
import com.ccfurniture.smarthome.DeviceType;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Pairing, and what the server does with the remote's buttons. */
public final class RemoteNetworking {
	/** Client to server: hand, button (or QUERY / SWITCH), action. */
	public static final Identifier BUTTON = CCFurniture.id("tv_remote_button");
	/** Server to client: a line saying what happened. */
	public static final Identifier STATUS = CCFurniture.id("tv_remote_status");

	public static final int QUERY = -1;
	public static final int SWITCH = -2;
	public static final int PRESS = 0;
	public static final int RELEASE = 1;
	public static final int TAP = 2;
	public static final int REPEAT = 3;

	public static void register() {
		Platform.onUseBlock((player, world, hand, hit) -> {
			ItemStack stack = player.getStackInHand(hand);
			if (player.isSpectator() || !(stack.getItem() instanceof SmartTvRemoteItem)) return ActionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			boolean home = world.getBlockState(pos).getBlock() instanceof SmartHomeServerBlock;
			if (!home && !CcComputers.isComputer(world.getBlockEntity(pos))) return ActionResult.PASS;
			if (!world.isClient) pair(player, world, stack, pos, home);
			return ActionResult.SUCCESS;
		});

		Net.serverReceiver(BUTTON, (server, player, buf) -> {
			Hand hand = buf.readBoolean() ? Hand.OFF_HAND : Hand.MAIN_HAND;
			int button = buf.readByte();
			int action = buf.readByte();
			server.execute(() -> handle(player, hand, button, action));
		});
	}

	private static void pair(PlayerEntity player, World world, ItemStack stack, BlockPos pos, boolean home) {
		BlockEntity be = world.getBlockEntity(pos);
		boolean allowed;
		if (home) {
			allowed = be instanceof SmartHomeServerBlockEntity server && (server.isOwner(player) || player.isCreativeLevelTwoOp());
		} else {
			allowed = CcComputers.isUsable(be, player) && (!CcComputers.isCommandComputer(be) || player.isCreativeLevelTwoOp());
		}
		if (!allowed) {
			player.sendMessage(Text.translatable("message.cc_furniture.remote_not_allowed"), true);
			return;
		}
		NbtCompound nbt = Compat.nbtForEdit(stack);
		nbt.putLong(home ? SmartTvRemoteItem.HOME : SmartTvRemoteItem.COMPUTER, pos.asLong());
		nbt.putString(home ? SmartTvRemoteItem.HOME_DIM : SmartTvRemoteItem.COMPUTER_DIM, dimension(world));
		nbt.putBoolean(SmartTvRemoteItem.HOME_MODE, home);
		Compat.setNbt(stack, nbt);
		player.sendMessage(Text.translatable(home ? "message.cc_furniture.remote_paired_home"
			: "message.cc_furniture.remote_paired_computer"), true);
	}

	private static String dimension(World world) { return world.getRegistryKey().getValue().toString(); }

	private static void handle(ServerPlayerEntity player, Hand hand, int id, int action) {
		ItemStack stack = player.getStackInHand(hand);
		if (!(stack.getItem() instanceof SmartTvRemoteItem) || player.isSpectator()) return;
		NbtCompound nbt = Compat.getNbt(stack);
		if (nbt == null || !nbt.contains(SmartTvRemoteItem.COMPUTER) && !nbt.contains(SmartTvRemoteItem.HOME)) {
			status(player, Text.translatable("message.cc_furniture.remote_unpaired"));
			return;
		}
		boolean home = nbt.getBoolean(SmartTvRemoteItem.HOME_MODE);
		if (id == SWITCH) {
			if (nbt.contains(home ? SmartTvRemoteItem.COMPUTER : SmartTvRemoteItem.HOME)) {
				home = !home;
				nbt.putBoolean(SmartTvRemoteItem.HOME_MODE, home);
				Compat.setNbt(stack, nbt);
			}
			id = QUERY;
		}
		RemoteButton button = id >= 0 && id < RemoteButton.values().length ? RemoteButton.values()[id] : null;
		if (button == null && id != QUERY) return;
		if (home) home(player, nbt, button, action);
		else computer(player, nbt, button, action);
	}

	/** The paired block entity if it is still in reach of the remote, else null (and says why). */
	@Nullable
	private static BlockEntity target(ServerPlayerEntity player, NbtCompound nbt, String key, String dimKey) {
		World world = player.getWorld();
		BlockPos pos = BlockPos.fromLong(nbt.getLong(key));
		double max = CCFurnitureConfig.smartHomeMaxDistance;
		if (!nbt.getString(dimKey).equals(dimension(world)) || !world.isChunkLoaded(pos)
			|| pos.getSquaredDistance(player.getBlockPos()) > max * max) {
			status(player, Text.translatable("message.cc_furniture.remote_no_signal"));
			return null;
		}
		return world.getBlockEntity(pos);
	}

	// ---- computer ----
	private static void computer(ServerPlayerEntity player, NbtCompound nbt, @Nullable RemoteButton button, int action) {
		BlockEntity be = target(player, nbt, SmartTvRemoteItem.COMPUTER, SmartTvRemoteItem.COMPUTER_DIM);
		if (be == null) return;
		if (!CcComputers.isComputer(be) || CcComputers.isCommandComputer(be) && !player.isCreativeLevelTwoOp()) {
			status(player, Text.translatable("message.cc_furniture.remote_no_signal"));
			return;
		}
		Object computer = CcComputers.running(be);
		if (computer == null) {
			status(player, Text.translatable("message.cc_furniture.remote_computer_off"));
			return;
		}
		if (button == null) {
			status(player, Text.translatable("message.cc_furniture.remote_computer_ready"));
			return;
		}
		if (action != RELEASE) {
			CcComputers.queueEvent(computer, "key", button.key, action == REPEAT);
			if (button == RemoteButton.SETTINGS) CcComputers.queueEvent(computer, "char", "*");
		}
		if (action == RELEASE || action == TAP) CcComputers.queueEvent(computer, "key_up", button.key);
	}

	// ---- smart home ----
	private static void home(ServerPlayerEntity player, NbtCompound nbt, @Nullable RemoteButton button, int action) {
		if (action == RELEASE) return;
		if (!(target(player, nbt, SmartTvRemoteItem.HOME, SmartTvRemoteItem.HOME_DIM) instanceof SmartHomeServerBlockEntity server)) return;
		if (!server.canControl(player)) {
			status(player, Text.translatable("message.cc_furniture.remote_not_allowed"));
			return;
		}
		List<SmartHomeServerBlockEntity.Entry> list = new ArrayList<>();
		for (var e : server.entries()) if (e.type() != DeviceType.MOTION_SENSOR) list.add(e);
		if (list.isEmpty()) {
			status(player, Text.translatable("message.cc_furniture.remote_no_devices"));
			return;
		}
		int at = 0;
		long selected = nbt.getLong(SmartTvRemoteItem.SELECTED);
		for (int i = 0; i < list.size(); i++) {
			if (server.devices().get(list.get(i).index()).pos.asLong() == selected) at = i;
		}
		var entry = list.get(at);
		int index = entry.index();
		String error = null;
		if (button != null) {
			switch (button) {
				case UP -> at = Math.floorMod(at - 1, list.size());
				case DOWN -> at = (at + 1) % list.size();
				case HOME -> at = 0;
				case BACK -> at = previousRoom(list, at);
				case LEFT, RIGHT -> {
					int step = button == RemoteButton.RIGHT ? 1 : -1;
					if (entry.type().isSmartLight()) server.setBrightness(index, entry.detail() % 10 + step);
					else if (entry.type() == DeviceType.THERMOSTAT) server.adjustTarget(index, step);
					else error = server.setPower(index, step > 0);
				}
				case CLICK -> {
					if (entry.type() == DeviceType.SMART_CAMERA || entry.type() == DeviceType.DOORBELL) {
						CameraNetworking.open(player, server, index);
					} else {
						error = server.toggle(index);
					}
				}
				case PAUSE -> error = server.setPower(index, false);
				case SETTINGS -> {
					if (entry.type().isSmartLight()) server.cycleColor(index);
					else if (entry.type() == DeviceType.SMART_DIMMER) server.cycleBrightness(index);
					else if (entry.type() == DeviceType.LOCKED_SMART_DOOR) server.toggleLocked(index);
					else if (entry.type() == DeviceType.THERMOSTAT) {
						Climate.Mode[] modes = Climate.Mode.values();
						server.setThermostatMode(index, modes[(entry.extra() % 10 + 1) % modes.length]);
					}
				}
			}
		}
		var shown = list.get(at);
		nbt.putLong(SmartTvRemoteItem.SELECTED, server.devices().get(shown.index()).pos.asLong());
		if (error != null) {
			status(player, Text.translatable(error));
			return;
		}
		// read again: the button may just have changed it
		for (var e : server.entries()) if (e.index() == shown.index()) status(player, describe(e, at, list.size()));
	}

	/** The first device of the room before the selected one's, going round. */
	private static int previousRoom(List<SmartHomeServerBlockEntity.Entry> list, int at) {
		int room = list.get(at).room();
		for (int step = 1; step <= SmartHomeServerBlockEntity.ROOMS; step++) {
			int wanted = Math.floorMod(room - step, SmartHomeServerBlockEntity.ROOMS);
			for (int i = 0; i < list.size(); i++) if (list.get(i).room() == wanted) return i;
		}
		return at;
	}

	private static Text describe(SmartHomeServerBlockEntity.Entry e, int at, int size) {
		MutableText name = e.name().isEmpty() ? Text.translatable(e.type().langKey()) : Text.literal(e.name());
		if (e.name().isEmpty() && e.number() > 0) name.append(" " + e.number());
		String p = "gui.cc_furniture.home.";
		Text state;
		if (e.type().isDoor()) {
			state = Text.translatable(p + (e.on() ? "door_open" : e.type() == DeviceType.SMART_DOOR ? "door_closed"
				: e.detail() == 1 ? "door_locked" : "door_unlocked"));
		} else if (e.type() == DeviceType.SMART_CAMERA || e.type() == DeviceType.DOORBELL) {
			state = Text.translatable(p + "view_camera");
		} else {
			MutableText on = Text.translatable(p + (e.on() ? "on" : "off"));
			if (e.type().isSmartLight() && e.on()) on.append(" " + e.detail() % 10 + "/4");
			if (e.type() == DeviceType.THERMOSTAT) on.append(", " + e.extra() / 10 + "\u00b0C");
			state = on;
		}
		return Text.translatable("message.cc_furniture.remote_device", at + 1, size, name, state);
	}

	private static void status(ServerPlayerEntity player, Text text) {
		PacketByteBuf buf = Net.newBuf();
		Compat.writeText(buf, text);
		Net.sendToPlayer(player, STATUS, buf);
	}

	private RemoteNetworking() {}
}
