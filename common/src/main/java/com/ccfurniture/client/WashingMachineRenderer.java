package com.ccfurniture.client;

import com.ccfurniture.CCFurniture;
import com.ccfurniture.block.WashingMachineBlock;
import com.ccfurniture.blockentity.WashingMachineBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

/** Tumbles two pieces of laundry behind the porthole while a cycle runs. */
public class WashingMachineRenderer implements BlockEntityRenderer<WashingMachineBlockEntity> {
	private static final Identifier CLOTH = CCFurniture.id("textures/block/mat_appliance_white.png");

	public WashingMachineRenderer(BlockEntityRendererFactory.Context ctx) {}

	@Override
	public void render(WashingMachineBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		World world = be.getWorld();
		if (world == null) return;
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof WashingMachineBlock) || !state.get(WashingMachineBlock.RUNNING)) return;

		float angle = ((world.getTime() % 360L) + tickDelta) * 18f % 360f;
		VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(CLOTH));

		matrices.push();
		matrices.translate(0.5, 0.5, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - state.get(WashingMachineBlock.FACING).asRotation()));
		// porthole centre: x 8, y 6.25, just in front of the drum
		matrices.translate(0.0, -1.75 / 16.0, -7.5 / 16.0);
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
		matrices.scale(1f / 16f, 1f / 16f, 1f / 16f);
		// quads facing the viewer (model front is -z)
		quad(vc, matrices.peek(), 0.5f, 0.5f, 3f, 2f, 0f, light, overlay);
		quad(vc, matrices.peek(), -3f, -2.2f, -0.2f, -0.4f, -0.05f, light, overlay);
		matrices.pop();
	}

	private static void quad(VertexConsumer vc, MatrixStack.Entry e, float x0, float y0, float x1, float y1,
	                         float z, int light, int overlay) {
		vertex(vc, e, x0, y0, z, 0f, 1f, light, overlay);
		vertex(vc, e, x1, y0, z, 1f, 1f, light, overlay);
		vertex(vc, e, x1, y1, z, 1f, 0f, light, overlay);
		vertex(vc, e, x0, y1, z, 0f, 0f, light, overlay);
	}

	private static void vertex(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float u, float v,
	                           int light, int overlay) {
		vc.vertex(e.getPositionMatrix(), x, y, z).color(255, 255, 255, 255).texture(u, v)
			.overlay(overlay).light(light).normal(e.getNormalMatrix(), 0f, 0f, -1f).next();
	}
}
