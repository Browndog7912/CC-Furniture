package com.ccfurniture.util;

import com.ccfurniture.CCFurniture;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** Grants the achievements that no vanilla trigger can notice (their only criterion is "done"). */
public final class Achievements {
	public static void grant(PlayerEntity player, String name) {
		if (!(player instanceof ServerPlayerEntity sp) || sp.getServer() == null) return;
		AdvancementEntry entry = sp.getServer().getAdvancementLoader().get(CCFurniture.id(name));
		if (entry != null) sp.getAdvancementTracker().grantCriterion(entry, "done");
	}

	private Achievements() {}
}
