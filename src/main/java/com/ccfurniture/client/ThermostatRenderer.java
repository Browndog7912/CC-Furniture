package com.ccfurniture.client;

import com.ccfurniture.block.ThermostatBlock;
import com.ccfurniture.blockentity.ThermostatBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

import java.util.Locale;

/** Draws the room temperature (large) with the target and mode below it on the thermostat's screen. */
public class ThermostatRenderer implements BlockEntityRenderer<ThermostatBlockEntity> {
	private final TextRenderer textRenderer;

	public ThermostatRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(ThermostatBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof ThermostatBlock)) return;

		matrices.push();
		matrices.translate(0.5, 0.5, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.get(ThermostatBlock.FACING).asRotation()));
		// the screen plate's face is at z = 13.75 px of a north-facing model
		matrices.translate(0.0, 0.0, (8.0 - 13.75) / 16.0 + 0.002);
		line(matrices, vertexConsumers, be.getRoomCelsius() + "°C", 0.232, 0.015f, 0x55FF88);
		line(matrices, vertexConsumers, "SET " + be.getTarget() + " " + be.getMode().name().toUpperCase(Locale.ROOT),
			0.062, 0.0065f, 0xB0E8FF);
		matrices.pop();
	}

	/** Centred text whose top is at the given height above the block's centre. */
	private void line(MatrixStack matrices, VertexConsumerProvider vertexConsumers, String text, double top,
	                  float scale, int color) {
		matrices.push();
		matrices.translate(0.0, top, 0.0);
		matrices.scale(scale, -scale, scale);
		textRenderer.draw(text, -textRenderer.getWidth(text) / 2f, 0f, color, false, matrices.peek().getPositionMatrix(),
			vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
		matrices.pop();
	}
}
