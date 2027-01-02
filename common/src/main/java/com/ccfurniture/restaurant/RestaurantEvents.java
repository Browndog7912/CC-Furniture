package com.ccfurniture.restaurant;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.item.LinkToolItem;
import com.ccfurniture.block.KitchenScreenBlock;
import com.ccfurniture.block.MenuBoardBlock;
import com.ccfurniture.block.RestaurantServerBlock;
import com.ccfurniture.block.TableScreenBlock;
import com.ccfurniture.blockentity.CounterScreenBlockEntity;
import com.ccfurniture.blockentity.KitchenScreenBlockEntity;
import com.ccfurniture.blockentity.MenuBoardBlockEntity;
import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
import com.ccfurniture.blockentity.TableScreenBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Linking with the Link Tool: right-click the restaurant server, then each kitchen screen, table screen, ordering
 * tablet and POS terminal.
 * Clicking a linked one again unlinks it. Also stops other players from breaking a restaurant server.
 */
public final class RestaurantEvents {
	public static void register() {
		Platform.onUseBlock((player, world, hand, hit) -> {
			ItemStack tool = player.getStackInHand(hand);
			if (player.isSpectator() || !(tool.getItem() instanceof LinkToolItem)) return ActionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			BlockState state = world.getBlockState(pos);
			boolean server = state.getBlock() instanceof RestaurantServerBlock;
			boolean kitchen = state.getBlock() instanceof KitchenScreenBlock;
			boolean board = state.getBlock() instanceof MenuBoardBlock;
			if (!server && !kitchen && !board && !(state.getBlock() instanceof TableScreenBlock)) return ActionResult.PASS;
			if (!world.isClient) {
				if (server) selectServer(player, world, pos, tool);
				else if (kitchen) linkKitchen(player, world, pos, tool);
				else if (board) linkBoard(player, world, pos, tool);
				else linkTable(player, world, pos, tool);
			}
			return ActionResult.SUCCESS;
		});

		Platform.onBeforeBreak((world, player, pos, state, blockEntity) -> {
			if (!(state.getBlock() instanceof RestaurantServerBlock)) return true;
			return !(blockEntity instanceof RestaurantServerBlockEntity server) || server.canBreak(player);
		});
	}

	/** Right-clicking the server itself: its settings, for the owner. */
	public static void openSettings(PlayerEntity player, World world, BlockPos pos) {
		if (!(world.getBlockEntity(pos) instanceof RestaurantServerBlockEntity server)) return;
		if (!server.canManage(player)) say(player, "message.cc_furniture.kitchen_not_owner");
		else if (player instanceof ServerPlayerEntity sp) server.openSettings(sp);
	}

	private static void selectServer(PlayerEntity player, World world, BlockPos pos, ItemStack tool) {
		if (!(world.getBlockEntity(pos) instanceof RestaurantServerBlockEntity server)) return;
		if (!server.canManage(player)) {
			say(player, "message.cc_furniture.kitchen_not_owner");
			return;
		}
		say(player, LinkToolItem.select(tool, LinkToolItem.RESTAURANT, world, pos)
			? "message.cc_furniture.kitchen_selected" : "message.cc_furniture.link_deselected");
	}

	/** The server selected on the tool, if this player may link things to it. */
	private static RestaurantServerBlockEntity selected(PlayerEntity player, World world, ItemStack tool) {
		BlockPos pos = LinkToolItem.selected(tool, LinkToolItem.RESTAURANT, world);
		if (pos == null || !world.isChunkLoaded(pos)
			|| !(world.getBlockEntity(pos) instanceof RestaurantServerBlockEntity server) || !server.canManage(player)) {
			return null;
		}
		return server;
	}

	private static boolean tooFar(RestaurantServerBlockEntity server, BlockPos pos) {
		double max = CCFurnitureConfig.kitchenMaxDistance;
		return server.getPos().getSquaredDistance(pos) > max * max;
	}

	private static void linkKitchen(PlayerEntity player, World world, BlockPos pos, ItemStack tool) {
		if (!(world.getBlockEntity(pos) instanceof KitchenScreenBlockEntity screen)) return;
		RestaurantServerBlockEntity server = selected(player, world, tool);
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
			say(player, "message.cc_furniture.kitchen_full", CCFurnitureConfig.kitchenMaxScreens);
			return;
		}
		screen.link(server.getPos());
		server.pushToKitchens();
		say(player, "message.cc_furniture.kitchen_linked");
	}

	private static void linkBoard(PlayerEntity player, World world, BlockPos pos, ItemStack tool) {
		if (!(world.getBlockEntity(pos) instanceof MenuBoardBlockEntity board)) return;
		RestaurantServerBlockEntity server = selected(player, world, tool);
		if (server == null) {
			say(player, "message.cc_furniture.link_select_first");
		} else if (board.isLinkedTo(server.getPos())) {
			board.unlink();
			say(player, "message.cc_furniture.board_unlinked");
		} else if (tooFar(server, pos)) {
			say(player, "message.cc_furniture.link_too_far", CCFurnitureConfig.kitchenMaxDistance);
		} else {
			board.link(server.getPos());
			say(player, "message.cc_furniture.board_linked");
		}
	}

	private static void linkTable(PlayerEntity player, World world, BlockPos pos, ItemStack tool) {
		if (!(world.getBlockEntity(pos) instanceof TableScreenBlockEntity table)) return;
		RestaurantServerBlockEntity server = selected(player, world, tool);
		if (server == null) {
			say(player, "message.cc_furniture.link_select_first");
			return;
		}
		boolean counter = table instanceof CounterScreenBlockEntity;
		if (table.isLinkedTo(server.getPos())) {
			server.unregisterTable(pos);
			table.unlink();
			say(player, counter ? "message.cc_furniture.counter_unlinked" : "message.cc_furniture.table_unlinked");
			return;
		}
		if (tooFar(server, pos)) {
			say(player, "message.cc_furniture.link_too_far", CCFurnitureConfig.kitchenMaxDistance);
			return;
		}
		unlinkFromOld(world, table.getServerPos(), pos, false);
		if (counter) {
			if (!server.registerCounter(pos)) {
				say(player, "message.cc_furniture.counter_full", CCFurnitureConfig.restaurantMaxTables);
				return;
			}
			table.link(server.getPos(), 0);
			say(player, "message.cc_furniture.counter_linked");
			return;
		}
		int number = server.registerTable(pos);
		if (number == 0) {
			say(player, "message.cc_furniture.table_full", CCFurnitureConfig.restaurantMaxTables);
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
