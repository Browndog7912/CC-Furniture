package com.ccfurniture.hotel;

import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.block.HotelDoorBlock;
import com.ccfurniture.block.HotelKioskBlock;
import com.ccfurniture.block.HotelServerBlock;
import com.ccfurniture.blockentity.HotelDoorBlockEntity;
import com.ccfurniture.blockentity.HotelLinkedBlockEntity;
import com.ccfurniture.blockentity.HotelServerBlockEntity;
import com.ccfurniture.item.LinkToolItem;
import com.ccfurniture.platform.Platform;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Linking with the Link Tool: right-click the hotel server, then each check-in desk and hotel door. Clicking a linked
 * one again unlinks it. Also stops other players from breaking a hotel's server and doors.
 */
public final class HotelEvents {
	public static void register() {
		Platform.onUseBlock((player, world, hand, hit) -> {
			ItemStack tool = player.getStackInHand(hand);
			if (player.isSpectator() || !(tool.getItem() instanceof LinkToolItem)) return ActionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			BlockState state = world.getBlockState(pos);
			boolean server = state.getBlock() instanceof HotelServerBlock;
			boolean door = state.getBlock() instanceof HotelDoorBlock;
			if (!server && !door && !(state.getBlock() instanceof HotelKioskBlock)) return ActionResult.PASS;
			if (!world.isClient) {
				if (server) select(player, world, pos, tool);
				else link(player, world, door ? HotelDoorBlock.lower(state, pos) : pos, tool);
			}
			return ActionResult.SUCCESS;
		});

		Platform.onBeforeBreak((world, player, pos, state, blockEntity) -> {
			if (state.getBlock() instanceof HotelServerBlock) {
				return !(blockEntity instanceof HotelServerBlockEntity server) || server.canBreak(player);
			}
			if (state.getBlock() instanceof HotelDoorBlock) {
				return !(world.getBlockEntity(HotelDoorBlock.lower(state, pos)) instanceof HotelDoorBlockEntity d) || d.canManage(player);
			}
			return true;
		});
	}

	private static void select(PlayerEntity player, World world, BlockPos pos, ItemStack tool) {
		if (!(world.getBlockEntity(pos) instanceof HotelServerBlockEntity server)) return;
		if (!server.canManage(player)) {
			say(player, "message.cc_furniture.hotel_not_owner");
			return;
		}
		say(player, LinkToolItem.select(tool, LinkToolItem.HOTEL, world, pos)
			? "message.cc_furniture.hotel_selected" : "message.cc_furniture.link_deselected");
	}

	private static void link(PlayerEntity player, World world, BlockPos pos, ItemStack tool) {
		if (!(world.getBlockEntity(pos) instanceof HotelLinkedBlockEntity target)) return;
		BlockPos selected = LinkToolItem.selected(tool, LinkToolItem.HOTEL, world);
		if (selected == null || !world.isChunkLoaded(selected)
			|| !(world.getBlockEntity(selected) instanceof HotelServerBlockEntity server) || !server.canManage(player)) {
			say(player, "message.cc_furniture.hotel_select_first");
			return;
		}
		HotelDoorBlockEntity door = target instanceof HotelDoorBlockEntity d ? d : null;
		// someone else's door, or a desk or door of someone else's hotel, stays theirs
		if (door != null && !door.canManage(player) || target.server() != null && !target.server().canManage(player)) {
			say(player, "message.cc_furniture.hotel_not_owner");
			return;
		}
		if (target.isLinkedTo(selected)) {
			if (door != null) server.removeDoor(pos);
			target.link(null);
			say(player, "message.cc_furniture.hotel_unlinked");
			return;
		}
		double max = CCFurnitureConfig.hotelMaxDistance;
		if (selected.getSquaredDistance(pos) > max * max) {
			say(player, "message.cc_furniture.hotel_too_far", CCFurnitureConfig.hotelMaxDistance);
			return;
		}
		if (door != null && target.server() != null) target.server().removeDoor(pos);
		target.link(selected);
		if (door != null) {
			door.setRoom(door.room() == 0 ? server.nextRoom() : door.room());
			say(player, "message.cc_furniture.hotel_door_linked", door.room());
		} else {
			say(player, "message.cc_furniture.hotel_linked");
		}
	}

	private static void say(PlayerEntity player, String key, Object... args) {
		player.sendMessage(Text.translatable(key, args), true);
	}

	private HotelEvents() {}
}
