package com.ccfurniture.client;

import com.ccfurniture.block.HotelKioskBlock;
import com.ccfurniture.blockentity.HotelDeskBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** "CHECK IN" on the screen of a hotel kiosk or terminal. */
public class HotelDeskRenderer implements BlockEntityRenderer<HotelDeskBlockEntity> {
	private final TextRenderer textRenderer;

	public HotelDeskRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(HotelDeskBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof HotelKioskBlock)) return;
		matrices.push();
		matrices.translate(0.5, 0.5, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.get(HotelKioskBlock.FACING).asRotation()));
		matrices.translate(0.0, 0.0, 1.5 / 16.0 + 0.002);
		line(matrices, vertexConsumers, be.isTerminal() ? "DESK" : "HOTEL", 0.15, 0.011f, 0xFFFFFF);
		line(matrices, vertexConsumers, be.isLinked() ? "CHECK IN" : "NOT LINKED", 0.03, 0.0072f, be.isLinked() ? 0x40E0FF : 0xFF5A4A);
		matrices.pop();
	}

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
