package com.ccfurniture.client;

import com.ccfurniture.block.HomeViewWallBlock;
import com.ccfurniture.blockentity.HomeViewBlockEntity;
import com.ccfurniture.smarthome.Wallpapers;
import com.ccfurniture.util.ClockTime;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.Identifier;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** The time on the home view's screen (and "Home" or "Not linked" under it). */
public class HomeViewRenderer implements BlockEntityRenderer<HomeViewBlockEntity> {
	private static final Identifier WHITE = new Identifier("cc_furniture", "textures/block/wallpaper_white.png");
	private final TextRenderer textRenderer;

	public HomeViewRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(HomeViewBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		if (!state.contains(HorizontalFacingBlock.FACING) || be.getWorld() == null) return;
		boolean wall = state.getBlock() instanceof HomeViewWallBlock;
		int minute = be.minuteOfDay(be.getWorld());
		String time = be.isTwentyFourHour() ? ClockTime.format(minute, true)
			: ClockTime.format(minute, false) + " " + ClockTime.meridiem(minute);

		matrices.push();
		matrices.translate(0.5, 0.5, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.get(HorizontalFacingBlock.FACING).asRotation()));
		// the screen's face: z = 14.4 px on the wall version, 6.9 px on the stand (north-facing models)
		matrices.translate(0.0, wall ? 0.0 : 0.0625, (8.0 - (wall ? 14.4 : 6.9)) / 16.0 + 0.002);
		// the wallpaper: a vertical gradient just in front of the screen
		float hw = wall ? 0.365f : 0.334f, hh = wall ? 0.24f : 0.209f;
		VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));
		int strips = 8;
		for (int i = 0; i < strips; i++) {
			float y1 = hh - 2 * hh * i / strips, y0 = hh - 2 * hh * (i + 1) / strips;
			int rgb = Wallpapers.at(be.getWallpaper(), (i + 0.5f) / strips);
			strip(vc, matrices.peek(), -hw, y0, hw, y1, rgb);
		}
		line(matrices, vertexConsumers, time, 0.13, 0.013f, 0xFFFFFF);
		line(matrices, vertexConsumers, be.isLinked() ? "HOME" : "NOT LINKED", -0.02, 0.0075f, be.isLinked() ? 0xF5D77A : 0xFF6A5A);
		matrices.pop();
	}

	private static void strip(VertexConsumer vc, MatrixStack.Entry e, float x0, float y0, float x1, float y1, int rgb) {
		float z = -0.001f;
		int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
		int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
		float[][] v = {{x0, y0, 0, 1}, {x1, y0, 1, 1}, {x1, y1, 1, 0}, {x0, y1, 0, 0}};
		for (float[] p : v) {
			vc.vertex(e.getPositionMatrix(), p[0], p[1], z).color(r, g, b, 255).texture(p[2], p[3])
				.overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(e.getNormalMatrix(), 0, 0, 1).next();
		}
	}

	private void line(MatrixStack matrices, VertexConsumerProvider vertexConsumers, String text, double top, float scale, int color) {
		matrices.push();
		matrices.translate(0.0, top, 0.0);
		matrices.scale(scale, -scale, scale);
		textRenderer.draw(text, -textRenderer.getWidth(text) / 2f, 0f, color, false, matrices.peek().getPositionMatrix(),
			vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
		matrices.pop();
	}
}
