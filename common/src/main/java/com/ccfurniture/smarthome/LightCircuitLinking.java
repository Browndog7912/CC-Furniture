package com.ccfurniture.smarthome;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.block.SmartLightBlock;
import com.ccfurniture.item.LightCircuitConnectorItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * The Light Circuits Connector on a smart light: the first light picked starts (or continues) a circuit and each
 * further light is wired to it. A light of the same circuit, or sneak + use on any light, disconnects it.
 */
public final class LightCircuitLinking {
	/** How far a new light may be from the picked one. */
	public static final int MAX_DISTANCE = 32;

	public static void register() {
		Platform.onUseBlock((player, world, hand, hit) -> {
			ItemStack stack = player.getStackInHand(hand);
			BlockPos pos = hit.getBlockPos();
			if (hand != Hand.MAIN_HAND || player.isSpectator() || !(stack.getItem() instanceof LightCircuitConnectorItem)
				|| !(world.getBlockState(pos).getBlock() instanceof SmartLightBlock) || !player.canModifyBlocks()) {
				return ActionResult.PASS;
			}
			if (world instanceof ServerWorld server) use(player, server, stack, pos);
			return ActionResult.SUCCESS;
		});
	}

	private static void use(PlayerEntity player, ServerWorld world, ItemStack stack, BlockPos pos) {
		LightCircuits circuits = LightCircuits.get(world);
		String dimension = world.getRegistryKey().getValue().toString();
		BlockPos picked = LightCircuitConnectorItem.selected(stack);
		if (picked != null && (!LightCircuitConnectorItem.selectedDimension(stack).equals(dimension)
			|| !(world.getBlockState(picked).getBlock() instanceof SmartLightBlock))) {
			picked = null;
		}
		boolean sameCircuit = picked != null && circuits.idAt(pos) != 0 && circuits.idAt(pos) == circuits.idAt(picked);

		if (player.isSneaking() || sameCircuit && !pos.equals(picked)) {
			if (pos.equals(picked)) LightCircuitConnectorItem.clear(stack);
			say(player, circuits.remove(pos) ? "message.cc_furniture.circuit_removed" : "message.cc_furniture.circuit_not_in");
			sparkle(world, pos);
		} else if (picked == null) {
			LightCircuitConnectorItem.select(stack, pos, dimension);
			say(player, "message.cc_furniture.circuit_selected", circuits.size(pos));
			show(world, circuits, pos);
		} else if (picked.equals(pos)) {
			LightCircuitConnectorItem.clear(stack);
			say(player, "message.cc_furniture.circuit_done", circuits.size(pos));
			show(world, circuits, pos);
		} else if (picked.getSquaredDistance(pos) > MAX_DISTANCE * MAX_DISTANCE) {
			say(player, "message.cc_furniture.circuit_too_far", MAX_DISTANCE);
		} else if (!circuits.connect(world, picked, pos)) {
			say(player, "message.cc_furniture.circuit_too_big", LightCircuits.MAX_LIGHTS);
		} else {
			say(player, "message.cc_furniture.circuit_connected", circuits.size(picked));
			show(world, circuits, picked);
		}
	}

	/** Sparks on every light of the circuit, so the player can see what is wired together. */
	private static void show(ServerWorld world, LightCircuits circuits, BlockPos pos) {
		if (circuits.idAt(pos) == 0) sparkle(world, pos);
		else for (BlockPos p : circuits.members(circuits.idAt(pos))) sparkle(world, p);
	}

	private static void sparkle(ServerWorld world, BlockPos pos) {
		world.spawnParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.25, 0.25, 0.25, 0.02);
	}

	private static void say(PlayerEntity player, String key, Object... args) {
		player.sendMessage(Text.translatable(key, args), true);
	}

	private LightCircuitLinking() {}
}
