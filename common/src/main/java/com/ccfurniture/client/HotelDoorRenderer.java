package com.ccfurniture.client;

import com.ccfurniture.block.HotelDoorBlock;
import com.ccfurniture.blockentity.HotelDoorBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** The room number on both sides of a closed hotel door. */
public class HotelDoorRenderer implements BlockEntityRenderer<HotelDoorBlockEntity> {
	private final TextRenderer textRenderer;

	public HotelDoorRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(HotelDoorBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof HotelDoorBlock) || state.get(HotelDoorBlock.OPEN) || be.room() == 0) return;
		String number = String.valueOf(be.room());
		for (int side = 0; side < 2; side++) {
			matrices.push();
			// the block entity is in the lower half; the number goes on the upper one
			matrices.translate(0.5, 1.5, 0.5);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.get(HotelDoorBlock.FACING).asRotation()));
			// the closed panel is the 3 px furthest from where the door faces
			matrices.translate(0.0, 0.0, side == 0 ? -5.0 / 16.0 + 0.003 : -0.5 - 0.003);
			if (side == 1) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));
			matrices.translate(0.0, 3.0 / 16.0, 0.0);
			matrices.scale(0.016f, -0.016f, 0.016f);
			textRenderer.draw(number, -textRenderer.getWidth(number) / 2f, 0f, 0xFFE8B0, false,
				matrices.peek().getPositionMatrix(), vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0,
				LightmapTextureManager.MAX_LIGHT_COORDINATE);
			matrices.pop();
		}
	}
}
