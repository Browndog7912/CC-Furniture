package com.ccfurniture.smarthome;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.util.Achievements;
import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.block.HomeViewStandBlock;
import com.ccfurniture.block.HomeViewWallBlock;
import com.ccfurniture.block.SmartHomeServerBlock;
import com.ccfurniture.blockentity.HomeViewBlockEntity;
import com.ccfurniture.blockentity.SmartHomeServerBlockEntity;
import com.ccfurniture.item.SmartHomeLinkItem;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The Smart Home Link: use it on the server to select it, then on each device or home view to link it.
 * Using it on a linked device again unlinks it. Only the server's owner can link things to it.
 */
public final class SmartHomeLinking {
	public static void register() {
		Platform.onUseBlock((player, world, hand, hit) -> {
			ItemStack stack = player.getStackInHand(hand);
			if (hand != Hand.MAIN_HAND || player.isSpectator() || !(stack.getItem() instanceof SmartHomeLinkItem)) {
				return ActionResult.PASS;
			}
			BlockPos pos = hit.getBlockPos();
			BlockState state = world.getBlockState(pos);
			boolean server = state.getBlock() instanceof SmartHomeServerBlock;
			boolean view = state.getBlock() instanceof HomeViewWallBlock || state.getBlock() instanceof HomeViewStandBlock;
			if (!server && !view && SmartDevices.typeOf(state) == null) return ActionResult.PASS;
			if (!world.isClient) {
				if (server) select(player, world, stack, pos);
				else if (view) linkView(player, world, stack, pos);
				else linkDevice(player, world, stack, SmartDevices.canonical(world, pos));
			}
			return ActionResult.SUCCESS;
		});

		Platform.onBeforeBreak((world, player, pos, state, blockEntity) -> {
			if (!(state.getBlock() instanceof SmartHomeServerBlock)) return true;
			return !(blockEntity instanceof SmartHomeServerBlockEntity server) || server.canBreak(player);
		});
	}

	private static void select(PlayerEntity player, World world, ItemStack stack, BlockPos pos) {
		if (!(world.getBlockEntity(pos) instanceof SmartHomeServerBlockEntity server)) return;
		if (!server.isOwner(player) && !player.isCreativeLevelTwoOp()) {
			say(player, "message.cc_furniture.home_not_owner");
			return;
		}
		SmartHomeLinkItem.select(stack, pos, world.getRegistryKey().getValue().toString());
		say(player, "message.cc_furniture.home_selected");
	}

	private static SmartHomeServerBlockEntity selected(PlayerEntity player, World world, ItemStack stack) {
		BlockPos pos = SmartHomeLinkItem.selectedServer(stack);
		if (pos == null || !SmartHomeLinkItem.selectedDimension(stack).equals(world.getRegistryKey().getValue().toString())
			|| !world.isChunkLoaded(pos) || !(world.getBlockEntity(pos) instanceof SmartHomeServerBlockEntity server)) {
			say(player, "message.cc_furniture.home_select_first");
			return null;
		}
		if (!server.isOwner(player) && !player.isCreativeLevelTwoOp()) {
			say(player, "message.cc_furniture.home_not_owner");
			return null;
		}
		return server;
	}

	private static void linkDevice(PlayerEntity player, World world, ItemStack stack, BlockPos pos) {
		SmartHomeServerBlockEntity server = selected(player, world, stack);
		if (server == null) return;
		DeviceType type = SmartDevices.typeOf(world.getBlockState(pos));
		String name = Text.translatable(type == null ? "" : type.langKey()).getString();
		switch (server.toggleLink(pos)) {
			case LINKED -> {
				say(player, "message.cc_furniture.home_linked", name);
				Achievements.grant(player, "smart_living");
				if (type != null && type.isDoor() && DoorGroups.of(world, pos).size() > 1) Achievements.grant(player, "double_doors");
			}
			case UNLINKED -> say(player, "message.cc_furniture.home_unlinked", name);
			case TOO_FAR -> say(player, "message.cc_furniture.home_too_far", CCFurnitureConfig.smartHomeMaxDistance);
			case TOO_MANY -> say(player, "message.cc_furniture.home_too_many", CCFurnitureConfig.smartHomeMaxDevices);
			case NOT_A_DEVICE -> say(player, "message.cc_furniture.home_gone");
		}
	}

	private static void linkView(PlayerEntity player, World world, ItemStack stack, BlockPos pos) {
		if (!(world.getBlockEntity(pos) instanceof HomeViewBlockEntity view)) return;
		SmartHomeServerBlockEntity server = selected(player, world, stack);
		if (server == null) return;
		if (view.getServerPos() != null && view.getServerPos().equals(server.getPos())) {
			view.unlink();
			say(player, "message.cc_furniture.home_view_unlinked");
			return;
		}
		double max = CCFurnitureConfig.smartHomeMaxDistance;
		if (server.getPos().getSquaredDistance(pos) > max * max) {
			say(player, "message.cc_furniture.home_too_far", CCFurnitureConfig.smartHomeMaxDistance);
			return;
		}
		view.link(server.getPos());
		say(player, "message.cc_furniture.home_view_linked");
	}

	private static void say(PlayerEntity player, String key, Object... args) {
		player.sendMessage(Text.translatable(key, args), true);
	}

	private SmartHomeLinking() {}
}
