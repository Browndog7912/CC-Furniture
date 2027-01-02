package com.ccfurniture.client;

import com.ccfurniture.block.KitchenScreenBlock;
import com.ccfurniture.blockentity.KitchenScreenBlockEntity;
import com.ccfurniture.restaurant.KitchenOrder;
import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** "KITCHEN" with the number of waiting, cooking and ready orders. */
public class KitchenScreenRenderer implements BlockEntityRenderer<KitchenScreenBlockEntity> {
	private final TextRenderer textRenderer;

	public KitchenScreenRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(KitchenScreenBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof KitchenScreenBlock)) return;

		matrices.push();
		matrices.translate(0.5, 0.5, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.get(KitchenScreenBlock.FACING).asRotation()));
		// the screen plate's face is at z = 12.6 px of a north-facing model
		matrices.translate(0.0, 0.0, (8.0 - 12.6) / 16.0 + 0.002);
		line(matrices, vertexConsumers, "KITCHEN", 0.29, 0.011f, 0xFFC040);
		line(matrices, vertexConsumers, "NEW " + be.count(KitchenOrder.WAITING), 0.16, 0.0085f, 0xFF6A5A);
		line(matrices, vertexConsumers, "COOK " + be.count(KitchenOrder.COOKING), 0.075, 0.0085f, 0xFFB030);
		line(matrices, vertexConsumers, "READY " + be.count(KitchenOrder.READY), -0.01, 0.0085f, 0x3CFF5A);
		if (be.calls() > 0) line(matrices, vertexConsumers, "CALL " + be.calls(), -0.095, 0.0085f, 0xFF3030);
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
