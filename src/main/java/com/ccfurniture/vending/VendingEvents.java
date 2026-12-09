package com.ccfurniture.vending;

import com.ccfurniture.block.VendingMachineBlock;
import com.ccfurniture.blockentity.VendingMachineBlockEntity;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

/** Sneak-click (owner GUI) and break protection. */
public final class VendingEvents {
	public static void register() {
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (player.isSpectator() || !player.isSneaking()) return ActionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			BlockState state = world.getBlockState(pos);
			if (!(state.getBlock() instanceof VendingMachineBlock)) return ActionResult.PASS;
			if (player instanceof ServerPlayerEntity serverPlayer) {
				VendingMachineBlockEntity machine = VendingMachineBlock.machineAt(world, pos, state);
				if (machine != null) machine.openOwnerScreen(serverPlayer);
			}
			// SUCCESS also stops the held item from being used or placed
			return ActionResult.SUCCESS;
		});

		// calcBlockBreakingDelta doesn't apply to creative players, so check again on the server
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (!(state.getBlock() instanceof VendingMachineBlock)) return true;
			VendingMachineBlockEntity machine = VendingMachineBlock.machineAt(world, pos, state);
			return machine == null || machine.canBreak(player);
		});
	}

	private VendingEvents() {}
}
