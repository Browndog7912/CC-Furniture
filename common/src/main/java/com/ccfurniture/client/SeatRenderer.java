package com.ccfurniture.client;

import com.ccfurniture.CCFurniture;
import com.ccfurniture.entity.SeatEntity;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;

/** The seat is invisible: the default renderer draws no model. */
public class SeatRenderer extends EntityRenderer<SeatEntity> {
	public SeatRenderer(EntityRendererFactory.Context ctx) {
		super(ctx);
	}

	@Override
	public Identifier getTexture(SeatEntity entity) {
		return CCFurniture.id("textures/block/mat_black.png");
	}
}
