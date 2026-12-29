package com.ccfurniture.client;

import com.ccfurniture.remote.RemoteButton;
import com.ccfurniture.remote.RemoteNetworking;
import com.ccfurniture.remote.SmartTvRemoteItem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

/** The client half of the Smart TV Remote: opening its screen, and keyboard mode. */
public final class RemoteClient {
	/** The keyboard keys for each button, in RemoteButton order. */
	private static final int[][] KEYS = {
		{GLFW.GLFW_KEY_UP}, {GLFW.GLFW_KEY_DOWN}, {GLFW.GLFW_KEY_LEFT}, {GLFW.GLFW_KEY_RIGHT},
		{GLFW.GLFW_KEY_BACKSPACE}, {GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT}, {GLFW.GLFW_KEY_TAB},
		{GLFW.GLFW_KEY_KP_MULTIPLY}, {GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER}};
	/** Ticks a key has been down; IGNORE until it has been let go. */
	private static final int[] held = new int[KEYS.length];
	private static final int IGNORE = -1;
	private static boolean keyboard;
	private static Hand hand = Hand.MAIN_HAND;
	private static long lastUse = -100;
	private static long ticks;

	public static void register() {
		SmartTvRemoteItem.clientUse = RemoteClient::use;
		ClientTickEvents.END_CLIENT_TICK.register(RemoteClient::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> keyboard = false);
		ClientPlayNetworking.registerGlobalReceiver(RemoteNetworking.STATUS, (client, handler, buf, responseSender) -> {
			Text text = buf.readText();
			client.execute(() -> {
				if (client.currentScreen instanceof RemoteScreen screen) screen.setStatus(text);
				else if (client.player != null) client.player.sendMessage(text, true);
			});
		});
	}

	private static void use(PlayerEntity player, Hand usedHand) {
		// holding right-click uses the item again and again: act on the first one only
		boolean repeat = ticks - lastUse < 6;
		lastUse = ticks;
		if (repeat) return;
		if (usedHand == Hand.OFF_HAND || player.isSneaking()) {
			setKeyboard(!keyboard, usedHand);
			player.sendMessage(Text.translatable(keyboard ? "message.cc_furniture.remote_keyboard_on"
				: "message.cc_furniture.remote_keyboard_off"), true);
		} else {
			setKeyboard(false, usedHand);
			MinecraftClient.getInstance().setScreen(new RemoteScreen(usedHand));
		}
	}

	private static void setKeyboard(boolean on, Hand usedHand) {
		releaseAll();
		keyboard = on;
		hand = usedHand;
	}

	/** Lets go of anything held down, and ignores keys that are down now until they are pressed again. */
	private static void releaseAll() {
		for (int i = 0; i < held.length; i++) {
			if (held[i] > 0 && RemoteButton.values()[i] != RemoteButton.HOME) send(hand, i, RemoteNetworking.RELEASE);
			held[i] = IGNORE;
		}
	}

	private static void tick(MinecraftClient client) {
		ticks++;
		if (!keyboard) return;
		if (client.player == null) {
			keyboard = false;
			return;
		}
		if (!(client.player.getStackInHand(hand).getItem() instanceof SmartTvRemoteItem)) {
			setKeyboard(false, hand);
			client.player.sendMessage(Text.translatable("message.cc_furniture.remote_keyboard_off"), true);
			return;
		}
		if (client.currentScreen != null) {      // typing in chat or a menu is not for the remote
			releaseAll();
			return;
		}
		long window = client.getWindow().getHandle();
		for (int i = 0; i < KEYS.length; i++) {
			boolean down = false;
			for (int key : KEYS[i]) down |= InputUtil.isKeyPressed(window, key);
			RemoteButton button = RemoteButton.values()[i];
			if (!down) {
				// Home is Shift, which also sneaks and switches this mode off: it counts when let go
				if (held[i] > 0) send(hand, i, button == RemoteButton.HOME ? RemoteNetworking.TAP : RemoteNetworking.RELEASE);
				held[i] = 0;
			} else if (held[i] != IGNORE) {
				held[i]++;
				if (button == RemoteButton.HOME) continue;
				if (held[i] == 1) send(hand, i, RemoteNetworking.PRESS);
				else if (button.repeats() && held[i] > 10 && held[i] % 3 == 0) send(hand, i, RemoteNetworking.REPEAT);
			}
		}
	}

	static void send(Hand from, int button, int action) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBoolean(from == Hand.OFF_HAND);
		buf.writeByte(button);
		buf.writeByte(action);
		ClientPlayNetworking.send(RemoteNetworking.BUTTON, buf);
	}

	private RemoteClient() {}
}
