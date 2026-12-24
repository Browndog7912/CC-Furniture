package com.ccfurniture.restaurant;

import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.block.KitchenScreenBlock;
import com.ccfurniture.block.RestaurantServerBlock;
import com.ccfurniture.block.TableScreenBlock;
import com.ccfurniture.blockentity.KitchenScreenBlockEntity;
import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
import com.ccfurniture.blockentity.TableScreenBlockEntity;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Linking: use the restaurant server (right-click, or sneak + right-click) to select it, then sneak + right-click
 * (empty main hand) each kitchen screen and table screen. Clicking a linked one again unlinks it.
 * Also stops other players from breaking a restaurant server.
 */
public final class RestaurantEvents {
	private static final int TIMEOUT = 20 * 60 * 2;

	private record Selection(RegistryKey<World> dimension, BlockPos server, long expires) {}

	private static final Map<UUID, Selection> SELECTED = new HashMap<>();

	public static void register() {
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (hand != Hand.MAIN_HAND || player.isSpectator() || !player.isSneaking()
				|| !player.getStackInHand(hand).isEmpty()) {
				return ActionResult.PASS;
			}
			BlockPos pos = hit.getBlockPos();
			BlockState state = world.getBlockState(pos);
			boolean server = state.getBlock() instanceof RestaurantServerBlock;
			boolean kitchen = state.getBlock() instanceof KitchenScreenBlock;
			if (!server && !kitchen && !(state.getBlock() instanceof TableScreenBlock)) return ActionResult.PASS;
			if (!world.isClient) {
				if (server) selectServer(player, world, pos, false);
				else if (kitchen) linkKitchen(player, world, pos);
				else linkTable(player, world, pos);
			}
			return ActionResult.SUCCESS;
		});

		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (!(state.getBlock() instanceof RestaurantServerBlock)) return true;
			return !(blockEntity instanceof RestaurantServerBlockEntity server) || server.canBreak(player);
		});
	}

	/** Selects a restaurant server for linking (owner only); optionally opens its settings. */
	public static void selectServer(PlayerEntity player, World world, BlockPos pos, boolean openSettings) {
		if (!(world.getBlockEntity(pos) instanceof RestaurantServerBlockEntity server)) return;
		if (!server.isOwner(player) && !player.isCreativeLevelTwoOp()) {
			say(player, "message.cc_furniture.kitchen_not_owner");
			return;
		}
		SELECTED.put(player.getUuid(), new Selection(world.getRegistryKey(), pos.toImmutable(), world.getTime() + TIMEOUT));
		say(player, "message.cc_furniture.kitchen_selected");
		if (openSettings && player instanceof ServerPlayerEntity sp) server.openSettings(sp);
	}

	private static RestaurantServerBlockEntity selected(PlayerEntity player, World world) {
		Selection selection = SELECTED.get(player.getUuid());
		if (selection == null || selection.expires() < world.getTime() || selection.dimension() != world.getRegistryKey()
			|| !world.isChunkLoaded(selection.server())
			|| !(world.getBlockEntity(selection.server()) instanceof RestaurantServerBlockEntity server)) {
			return null;
		}
		return server;
	}

	private static boolean tooFar(RestaurantServerBlockEntity server, BlockPos pos) {
		double max = CCFurnitureConfig.kitchenMaxDistance;
		return server.getPos().getSquaredDistance(pos) > max * max;
	}

	private static void linkKitchen(PlayerEntity player, World world, BlockPos pos) {
		if (!(world.getBlockEntity(pos) instanceof KitchenScreenBlockEntity screen)) return;
		RestaurantServerBlockEntity server = selected(player, world);
		if (server == null) {
			say(player, "message.cc_furniture.link_select_first");
			return;
		}
		if (screen.isLinkedTo(server.getPos())) {
			server.unregisterKitchen(pos);
			screen.unlink();
			say(player, "message.cc_furniture.kitchen_unlinked");
			return;
		}
		if (tooFar(server, pos)) {
			say(player, "message.cc_furniture.link_too_far", CCFurnitureConfig.kitchenMaxDistance);
			return;
		}
		unlinkFromOld(world, screen.getServerPos(), pos, true);
		if (!server.registerKitchen(pos)) {
			say(player, "message.cc_furniture.kitchen_full", RestaurantServerBlockEntity.MAX_KITCHENS);
			return;
		}
		screen.link(server.getPos());
		server.pushToKitchens();
		say(player, "message.cc_furniture.kitchen_linked");
	}

	private static void linkTable(PlayerEntity player, World world, BlockPos pos) {
		if (!(world.getBlockEntity(pos) instanceof TableScreenBlockEntity table)) return;
		RestaurantServerBlockEntity server = selected(player, world);
		if (server == null) {
			say(player, "message.cc_furniture.link_select_first");
			return;
		}
		if (table.isLinkedTo(server.getPos())) {
			server.unregisterTable(pos);
			table.unlink();
			say(player, "message.cc_furniture.table_unlinked");
			return;
		}
		if (tooFar(server, pos)) {
			say(player, "message.cc_furniture.link_too_far", CCFurnitureConfig.kitchenMaxDistance);
			return;
		}
		unlinkFromOld(world, table.getServerPos(), pos, false);
		int number = server.registerTable(pos);
		if (number == 0) {
			say(player, "message.cc_furniture.table_full", RestaurantServerBlockEntity.MAX_TABLES);
			return;
		}
		table.link(server.getPos(), number);
		say(player, "message.cc_furniture.table_linked", number);
	}

	/** Moving a screen from another restaurant. */
	private static void unlinkFromOld(World world, BlockPos old, BlockPos pos, boolean kitchen) {
		if (old == null || !world.isChunkLoaded(old)
			|| !(world.getBlockEntity(old) instanceof RestaurantServerBlockEntity oldServer)) {
			return;
		}
		if (kitchen) oldServer.unregisterKitchen(pos);
		else oldServer.unregisterTable(pos);
	}

	private static void say(PlayerEntity player, String key, Object... args) {
		player.sendMessage(Text.translatable(key, args), true);
	}

	private RestaurantEvents() {}
}
