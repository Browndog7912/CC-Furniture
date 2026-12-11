package com.ccfurniture.climate;

import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.block.ClimateUnitBlock;
import com.ccfurniture.block.ThermostatBlock;
import com.ccfurniture.blockentity.ClimateUnitBlockEntity;
import com.ccfurniture.blockentity.ThermostatBlockEntity;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Linking: sneak + right-click a thermostat, then sneak + right-click each air conditioner or heater
 * (empty main hand). Clicking a linked unit again unlinks it.
 */
public final class ClimateLinking {
	private static final int TIMEOUT = 20 * 60;

	private record Selection(RegistryKey<World> dimension, BlockPos thermostat, long expires) {}

	private static final Map<UUID, Selection> SELECTED = new HashMap<>();

	public static void register() {
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (hand != Hand.MAIN_HAND || player.isSpectator() || !player.isSneaking()
				|| !player.getStackInHand(hand).isEmpty()) {
				return ActionResult.PASS;
			}
			BlockPos pos = hit.getBlockPos();
			BlockState state = world.getBlockState(pos);
			boolean thermostat = state.getBlock() instanceof ThermostatBlock;
			if (!thermostat && !(state.getBlock() instanceof ClimateUnitBlock)) return ActionResult.PASS;
			if (!world.isClient) {
				if (thermostat) select(player, world, pos);
				else link(player, world, pos);
			}
			return ActionResult.SUCCESS;
		});
	}

	private static void select(PlayerEntity player, World world, BlockPos pos) {
		SELECTED.put(player.getUuid(), new Selection(world.getRegistryKey(), pos.toImmutable(), world.getTime() + TIMEOUT));
		say(player, "message.cc_furniture.climate_selected");
	}

	private static void link(PlayerEntity player, World world, BlockPos pos) {
		if (!(world.getBlockEntity(pos) instanceof ClimateUnitBlockEntity unit)) return;
		Selection selection = SELECTED.get(player.getUuid());
		if (selection == null || selection.expires() < world.getTime() || selection.dimension() != world.getRegistryKey()
			|| !(world.getBlockEntity(selection.thermostat()) instanceof ThermostatBlockEntity thermostat)) {
			say(player, "message.cc_furniture.climate_select_first");
			return;
		}
		if (selection.thermostat().equals(unit.getThermostat())) {
			thermostat.removeUnit(pos);
			say(player, "message.cc_furniture.climate_unlinked");
		} else {
			say(player, "message.cc_furniture.climate_" + thermostat.addUnit(unit),
				CCFurnitureConfig.thermostatMaxDistance, CCFurnitureConfig.thermostatMaxUnits);
		}
	}

	private static void say(PlayerEntity player, String key, Object... args) {
		player.sendMessage(Text.translatable(key, args), true);
	}

	private ClimateLinking() {}
}
