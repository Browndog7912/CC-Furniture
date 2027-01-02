package com.ccfurniture.entity;

import com.ccfurniture.CCFurniture;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
	public static final EntityType<SeatEntity> SEAT = Registry.register(Registries.ENTITY_TYPE,
		CCFurniture.id("seat"),
		EntityType.Builder.<SeatEntity>create(SeatEntity::new, SpawnGroup.MISC)
			.setDimensions(0.0f, 0.0f)
			.disableSaving()
			.disableSummon()
			.build("seat"));

	public static void register() {
		// Touching this class runs the static initializer above.
	}

	private ModEntities() {}
}
