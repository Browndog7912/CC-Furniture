package com.ccfurniture.climate;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.CCFurnitureConfig;
import com.ccfurniture.item.LinkToolItem;
import com.ccfurniture.block.ClimateUnitBlock;
import com.ccfurniture.block.ThermostatBlock;
import com.ccfurniture.blockentity.ClimateUnitBlockEntity;
import com.ccfurniture.blockentity.ThermostatBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Linking with the Link Tool: right-click a thermostat, then each air conditioner or heater.
 * Clicking a linked unit again unlinks it.
 */
public final class ClimateLinking {
	public static void register() {
		Platform.onUseBlock((player, world, hand, hit) -> {
			ItemStack tool = player.getStackInHand(hand);
			if (player.isSpectator() || !(tool.getItem() instanceof LinkToolItem)) return ActionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			BlockState state = world.getBlockState(pos);
			boolean thermostat = state.getBlock() instanceof ThermostatBlock;
			if (!thermostat && !(state.getBlock() instanceof ClimateUnitBlock)) return ActionResult.PASS;
			if (!world.isClient) {
				if (thermostat) {
					say(player, LinkToolItem.select(tool, LinkToolItem.THERMOSTAT, world, pos)
						? "message.cc_furniture.climate_selected" : "message.cc_furniture.link_deselected");
				} else {
					link(player, world, pos, LinkToolItem.selected(tool, LinkToolItem.THERMOSTAT, world));
				}
			}
			return ActionResult.SUCCESS;
		});
	}

	private static void link(PlayerEntity player, World world, BlockPos pos, BlockPos selected) {
		if (!(world.getBlockEntity(pos) instanceof ClimateUnitBlockEntity unit)) return;
		if (selected == null || !world.isChunkLoaded(selected)
			|| !(world.getBlockEntity(selected) instanceof ThermostatBlockEntity thermostat)) {
			say(player, "message.cc_furniture.climate_select_first");
			return;
		}
		if (selected.equals(unit.getThermostat())) {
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
