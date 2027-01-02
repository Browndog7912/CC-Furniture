package com.ccfurniture.client;

import com.ccfurniture.CCFurniture;
import com.ccfurniture.block.CeilingFanBlock;
import com.ccfurniture.blockentity.CeilingFanBlockEntity;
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

/** Draws the four ceiling fan blades and spins them, easing between speeds and directions. */
public class CeilingFanRenderer implements BlockEntityRenderer<CeilingFanBlockEntity> {
	private static final Identifier BLADE = CCFurniture.id("textures/block/mat_wood.png");
	private static final Identifier ARM = CCFurniture.id("textures/block/mat_steel.png");
	/** Degrees per tick for speeds 0 to 3. */
	private static final float[] SPEEDS = {0f, 8f, 17f, 28f};

	public CeilingFanRenderer(BlockEntityRendererFactory.Context ctx) {}

	@Override
	public void render(CeilingFanBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		World world = be.getWorld();
		if (world == null) return;
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof CeilingFanBlock)) return;

		float now = world.getTime() + tickDelta;
		float dt = be.lastTime < 0f ? 0f : Math.min(5f, Math.max(0f, now - be.lastTime));
		be.lastTime = now;
		float target = SPEEDS[state.get(CeilingFanBlock.SPEED)] * (state.get(CeilingFanBlock.REVERSED) ? -1f : 1f);
		be.velocity += (target - be.velocity) * Math.min(1f, 0.06f * dt);
		if (target == 0f && Math.abs(be.velocity) < 0.05f) be.velocity = 0f;
		be.spin = (be.spin + be.velocity * dt) % 360f;

		matrices.push();
		matrices.translate(0.5, 10.5 / 16.0, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(be.spin));
		matrices.scale(1f / 16f, 1f / 16f, 1f / 16f);

		// one pass per texture, so each buffer is finished before the next is requested
		VertexConsumer arms = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(ARM));
		for (int i = 0; i < 4; i++) {
			matrices.push();
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 90f));
			box(arms, matrices.peek(), 3f, -0.25f, -0.5f, 5.5f, 0.25f, 0.5f, light, overlay);
			matrices.pop();
		}
		VertexConsumer blades = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(BLADE));
		for (int i = 0; i < 4; i++) {
			matrices.push();
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(i * 90f));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(10f));   // blade pitch
			box(blades, matrices.peek(), 5f, -0.2f, -1.75f, 15f, 0.2f, 1.75f, light, overlay);
			matrices.pop();
		}
		matrices.pop();
	}

	private static void box(VertexConsumer vc, MatrixStack.Entry e, float x0, float y0, float z0,
	                        float x1, float y1, float z1, int light, int overlay) {
		quad(vc, e, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1, light, overlay);   // north
		quad(vc, e, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0, 0, 1, light, overlay);    // south
		quad(vc, e, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0, light, overlay);   // west
		quad(vc, e, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0, light, overlay);    // east
		quad(vc, e, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0, light, overlay);    // up
		quad(vc, e, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0, light, overlay);   // down
	}

	private static void quad(VertexConsumer vc, MatrixStack.Entry e,
	                         float ax, float ay, float az, float bx, float by, float bz,
	                         float cx, float cy, float cz, float dx, float dy, float dz,
	                         float nx, float ny, float nz, int light, int overlay) {
		vertex(vc, e, ax, ay, az, 0f, 1f, nx, ny, nz, light, overlay);
		vertex(vc, e, bx, by, bz, 1f, 1f, nx, ny, nz, light, overlay);
		vertex(vc, e, cx, cy, cz, 1f, 0f, nx, ny, nz, light, overlay);
		vertex(vc, e, dx, dy, dz, 0f, 0f, nx, ny, nz, light, overlay);
	}

	private static void vertex(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float u, float v,
	                           float nx, float ny, float nz, int light, int overlay) {
		vc.vertex(e.getPositionMatrix(), x, y, z).color(255, 255, 255, 255).texture(u, v)
			.overlay(overlay).light(light).normal(e.getNormalMatrix(), nx, ny, nz).next();
	}
}
