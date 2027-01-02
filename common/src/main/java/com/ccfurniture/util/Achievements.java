package com.ccfurniture.util;

import com.ccfurniture.CCFurniture;
//#if MC >= 12002
import net.minecraft.advancement.AdvancementEntry;
//#else
import net.minecraft.advancement.Advancement;
//#endif
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** Grants the achievements that no vanilla trigger can notice (their only criterion is "done"). */
public final class Achievements {
	public static void grant(PlayerEntity player, String name) {
		if (!(player instanceof ServerPlayerEntity sp) || sp.getServer() == null) return;
//#if MC >= 12002
		AdvancementEntry entry = sp.getServer().getAdvancementLoader().get(CCFurniture.id(name));
//#else
		Advancement entry = sp.getServer().getAdvancementLoader().get(CCFurniture.id(name));
//#endif
		if (entry != null) sp.getAdvancementTracker().grantCriterion(entry, "done");
	}

	private Achievements() {}
}
