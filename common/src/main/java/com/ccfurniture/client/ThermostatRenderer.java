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
		line(matrices, vertexConsumers, be.getRoomCelsius() + "°C", 0.232, 0.015f, temperatureColor(be.getRoomCelsius()));
		line(matrices, vertexConsumers, "SET " + be.getTarget() + " " + be.getMode().name().toUpperCase(Locale.ROOT),
			0.062, 0.0065f, 0xB0E8FF);
		matrices.pop();
	}

	private static final int[] RAMP_CELSIUS = {0, 10, 21, 30, 40};
	private static final int[] RAMP_COLOR = {0x3A7DFF, 0x00E5FF, 0x3CFF5A, 0xFFEE00, 0xFF2A1A};

	/** Bright ramp: blue (0 and below), cyan (10), green (21), yellow (30), red (40 and above), blended between. */
	public static int temperatureColor(int celsius) {
		if (celsius <= RAMP_CELSIUS[0]) return RAMP_COLOR[0];
		for (int i = 1; i < RAMP_CELSIUS.length; i++) {
			if (celsius <= RAMP_CELSIUS[i]) {
				float t = (celsius - RAMP_CELSIUS[i - 1]) / (float) (RAMP_CELSIUS[i] - RAMP_CELSIUS[i - 1]);
				int rgb = 0;
				for (int shift = 16; shift >= 0; shift -= 8) {
					int a = (RAMP_COLOR[i - 1] >> shift) & 0xFF, b = (RAMP_COLOR[i] >> shift) & 0xFF;
					rgb |= Math.round(a + (b - a) * t) << shift;
				}
				return rgb;
			}
		}
		return RAMP_COLOR[RAMP_COLOR.length - 1];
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
