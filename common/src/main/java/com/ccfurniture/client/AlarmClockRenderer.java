package com.ccfurniture.client;

import com.ccfurniture.block.AlarmClockBlock;
import com.ccfurniture.blockentity.AlarmClockBlockEntity;
import com.ccfurniture.util.ClockTime;
import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Draws the time on the clock's screen, with a small label for the time source underneath. */
public class AlarmClockRenderer implements BlockEntityRenderer<AlarmClockBlockEntity> {
	private static final int TIME_COLOR = 0xFFFFFF;
	private static final int LABEL_COLOR = 0xB0B0B0;
	private final TextRenderer textRenderer;

	public AlarmClockRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(AlarmClockBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof AlarmClockBlock) || be.getWorld() == null) return;

		int minute = be.minuteOfDay(be.getWorld());
		boolean h24 = be.isTwentyFourHour();
		String time = ClockTime.format(minute, h24);
		if (!h24) time += " " + ClockTime.meridiem(minute);

		matrices.push();
		matrices.translate(0.5, 0.5, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.get(AlarmClockBlock.FACING).asRotation()));
		// the screen's face is at z = 3.8 px of a north-facing model (same convention as ThermostatRenderer)
		matrices.translate(0.0, 0.0, (8.0 - 3.8) / 16.0 + 0.002);

		// fit the time into the 12 x 4 px lit area
		float width = textRenderer.getWidth(time);
		float scale = (float) Math.min(0.70 / width, 0.25 / 8.0);
		line(matrices, vertexConsumers, time, (6.4 - 8.0) / 16.0 + 4 * scale, scale, TIME_COLOR);
		line(matrices, vertexConsumers, be.isServerTime() ? "SERVER" : "GAME", (3.7 - 8.0) / 16.0 + 4 * 0.0065, 0.0065f,
			LABEL_COLOR);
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
