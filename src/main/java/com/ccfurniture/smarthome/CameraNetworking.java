package com.ccfurniture.smarthome;

import com.ccfurniture.CCFurniture;
import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: the home's cameras and which one to show. The client draws the view itself. */
public final class CameraNetworking {
	public static final Identifier VIEW = CCFurniture.id("camera_view");

	/** @param device which linked device to start with, or -1 for the first camera */
	public static void open(ServerPlayerEntity player, SmartHomeServerBlockEntity server, int device) {
		List<SmartHomeServerBlockEntity.Entry> cameras = new ArrayList<>();
		int start = 0;
		for (SmartHomeServerBlockEntity.Entry e : server.entries()) {
			if (e.type() != DeviceType.SMART_CAMERA && e.type() != DeviceType.DOORBELL) continue;
			if (e.index() == device) start = cameras.size();
			cameras.add(e);
		}
		if (cameras.isEmpty()) {
			player.sendMessage(Text.translatable("message.cc_furniture.no_cameras"), true);
			return;
		}
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeInt(start);
		buf.writeInt(cameras.size());
		for (SmartHomeServerBlockEntity.Entry e : cameras) {
			buf.writeBlockPos(server.devices().get(e.index()).pos);
			buf.writeString(e.name(), 64);
			buf.writeInt(e.number());
			buf.writeString(e.type().langKey(), 64);
		}
		ServerPlayNetworking.send(player, VIEW, buf);
		com.ccfurniture.util.Achievements.grant(player, "say_cheese");
	}

	private CameraNetworking() {}
}
