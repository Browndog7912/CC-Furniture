package com.ccfurniture.client;

import com.ccfurniture.block.WallShelfBlock;
import com.ccfurniture.blockentity.WallShelfBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;

/** Draws the three items standing on a wall shelf. */
public class WallShelfRenderer implements BlockEntityRenderer<WallShelfBlockEntity> {
	private final ItemRenderer itemRenderer;

	public WallShelfRenderer(BlockEntityRendererFactory.Context ctx) {
		this.itemRenderer = ctx.getItemRenderer();
	}

	@Override
	public void render(WallShelfBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof WallShelfBlock)) return;
		for (int i = 0; i < be.size(); i++) {
			ItemStack stack = be.getStack(i);
			if (stack.isEmpty()) continue;
			matrices.push();
			matrices.translate(0.5, 0.5, 0.5);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - state.get(WallShelfBlock.FACING).asRotation()));
			// spot 0 is on the viewer's left (+x in model space)
			matrices.translate((1 - i) * 5.0 / 16.0, 1.9 / 16.0, 4.5 / 16.0);
			matrices.scale(0.6f, 0.6f, 0.6f);
			itemRenderer.renderItem(stack, ModelTransformationMode.FIXED, light, overlay, matrices, vertexConsumers,
				be.getWorld(), i);
			matrices.pop();
		}
	}
}
