package com.ccfurniture.client;

import com.ccfurniture.util.Compat;
import com.ccfurniture.block.HomeViewWallBlock;
import com.ccfurniture.blockentity.HomeViewBlockEntity;
import com.ccfurniture.smarthome.Wallpapers;
import com.ccfurniture.util.ClockFaces;
import com.ccfurniture.util.ClockTime;
import com.ccfurniture.util.HomeApps;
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
import net.minecraft.text.Text;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

/**
 * The face on the home view's screen: a digital, analog or flip clock, or the weather. Shapes are flat rectangles of the
 * white texture, all drawn first; the text goes on top afterwards.
 */
public class HomeViewRenderer implements BlockEntityRenderer<HomeViewBlockEntity> {
	private static final Identifier WHITE = Compat.id("cc_furniture", "textures/block/wallpaper_white.png");
	private final TextRenderer textRenderer;

	public HomeViewRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(HomeViewBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		World world = be.getWorld();
		if (!state.contains(HorizontalFacingBlock.FACING) || world == null) return;
		boolean wall = state.getBlock() instanceof HomeViewWallBlock;
		int minute = be.minuteOfDay(world);
		boolean h24 = be.isTwentyFourHour();
		String time = h24 ? ClockTime.format(minute, true) : ClockTime.format(minute, false) + " " + ClockTime.meridiem(minute);
		HomeApps apps = be.apps();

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
			rect(vc, matrices.peek(), -hw, y0, hw, y1, -0.001f, rgb);
		}
		float k = hh / 0.24f;     // the stand's screen is a bit smaller
		int code = !world.getDimension().hasSkyLight() ? 3 : world.isThundering() ? 2 : world.isRaining() ? 1 : 0;
		boolean day = Math.floorMod(world.getTimeOfDay(), 24000L) < 12500;
		boolean ringing = apps.ringing != HomeApps.RING_NONE;
		boolean blink = ringing && world.getTime() / 10 % 2 == 0;
		if (blink) rect(vc, matrices.peek(), -hw, -hh, hw, -hh + 0.07f * k, -0.0006f, 0xD8402F);

		// shapes first (all in one buffer), then the text
		switch (apps.face) {
			case HomeApps.FACE_ANALOG -> analog(vc, matrices, minute, k);
			case HomeApps.FACE_FLIP -> flipCards(vc, matrices.peek(), k);
			case HomeApps.FACE_WEATHER -> weatherIcon(vc, matrices.peek(), code, day, k);
			default -> {}
		}
		switch (apps.face) {
			case HomeApps.FACE_ANALOG -> {
				if (!h24) line(matrices, vertexConsumers, ClockTime.meridiem(minute), 0.0, -0.27 * k, 0.006f * k, 0xFFFFFF);
			}
			case HomeApps.FACE_FLIP -> {
				String[] digits = ClockFaces.flipDigits(minute, h24);
				for (int i = 0; i < 4; i++) line(matrices, vertexConsumers, digits[i], 0.09 * k, cardX(i) * k, 0.02f * k, 0xF2F4F8);
				line(matrices, vertexConsumers, ":", 0.07 * k, 0, 0.015f * k, 0xFFFFFF);
				if (!h24) line(matrices, vertexConsumers, ClockTime.meridiem(minute), -0.11 * k, 0, 0.007f * k, 0xFFFFFF);
			}
			case HomeApps.FACE_WEATHER -> {
				String[] ids = {"clear", "rain", "thunder", "none"};
				line(matrices, vertexConsumers, time, 0.11 * k, 0.11 * k, 0.0085f * k, 0xFFFFFF);
				line(matrices, vertexConsumers, Text.translatable("gui.cc_furniture.home.weather_" + ids[code]).getString(),
					0.0, 0.11 * k, 0.008f * k, 0xF5D77A);
			}
			default -> line(matrices, vertexConsumers, time, 0.13 * k, 0, 0.013f, 0xFFFFFF);
		}
		// along the bottom: a ringing timer or alarm, or whether it is linked
		if (ringing) {
			String what = apps.ringing == HomeApps.RING_TIMER ? "home.timer_done" : "home.alarm_ringing";
			line(matrices, vertexConsumers, Text.translatable("gui.cc_furniture." + what).getString(), -hh + 0.06 * k, 0, 0.006f * k, 0xFFFFFF);
		} else if (!be.isLinked()) {
			line(matrices, vertexConsumers, "NOT LINKED", -hh + 0.06 * k, 0, 0.0055f * k, 0xFF6A5A);
		} else if (apps.face == HomeApps.FACE_DIGITAL) {
			line(matrices, vertexConsumers, "HOME", -0.02, 0, 0.0075f, 0xF5D77A);
		}
		matrices.pop();
	}

	private static void analog(VertexConsumer vc, MatrixStack matrices, int minute, float k) {
		float radius = 0.2f * k;
		// the dial: thin strips make a circle
		int n = 24;
		for (int i = 0; i < n; i++) {
			float y0 = -radius + 2 * radius * i / n, y1 = -radius + 2 * radius * (i + 1) / n;
			float mid = (y0 + y1) / 2, half = (float) Math.sqrt(Math.max(0, radius * radius - mid * mid));
			rect(vc, matrices.peek(), -half, y0, half, y1, -0.0008f, 0xE8ECF2);
		}
		for (int i = 0; i < 12; i++) bar(vc, matrices, i * 30, radius * (i % 3 == 0 ? 0.74f : 0.84f), radius * 0.94f, 0.008f * k, -0.0006f, 0x1A1D24);
		bar(vc, matrices, ClockFaces.hourAngle(minute), -0.02f * k, radius * 0.52f, 0.018f * k, -0.0004f, 0x1A1D24);
		bar(vc, matrices, ClockFaces.minuteAngle(minute), -0.025f * k, radius * 0.8f, 0.01f * k, -0.0002f, 0x1A1D24);
		float c = 0.012f * k;
		rect(vc, matrices.peek(), -c, -c, c, c, 0f, 0xFF5A4A);
	}

	/** Where flip card i sits (its middle), before scaling. */
	private static float cardX(int i) { return new float[] {-0.225f, -0.108f, 0.108f, 0.225f}[i]; }

	private static void flipCards(VertexConsumer vc, MatrixStack.Entry e, float k) {
		for (int i = 0; i < 4; i++) {
			float x = cardX(i) * k, w = 0.052f * k;
			rect(vc, e, x - w, -0.075f * k, x + w, 0.11f * k, -0.0006f, 0x262B35);
			rect(vc, e, x - w, 0.015f * k, x + w, 0.02f * k, 0.0012f, 0x05060A);       // the hinge, in front of the digit
		}
	}

	private static void weatherIcon(VertexConsumer vc, MatrixStack.Entry e, int code, boolean day, float k) {
		float x = -0.17f * k, y = 0.04f * k, u = 0.012f * k;      // u: one pixel of the icon
		if (code == 0) {
			int color = day ? 0xFFD84A : 0xE8ECF2;
			rect(vc, e, x - 3 * u, y - 6 * u, x + 3 * u, y + 6 * u, -0.0006f, color);
			rect(vc, e, x - 6 * u, y - 3 * u, x + 6 * u, y + 3 * u, -0.0006f, color);
			rect(vc, e, x - 5 * u, y - 5 * u, x + 5 * u, y + 5 * u, -0.0006f, color);
			if (!day) rect(vc, e, x, y, x + 6 * u, y + 6 * u, -0.0004f, 0x2A2F3A);       // crescent
			return;
		}
		if (code == 3) {
			rect(vc, e, x - 5 * u, y - u, x + 5 * u, y + u, -0.0006f, 0x8A93A3);
			return;
		}
		int cloud = code == 2 ? 0x6C7587 : 0xC4CBD8;
		rect(vc, e, x - 8 * u, y - u, x + 8 * u, y + 4 * u, -0.0006f, cloud);
		rect(vc, e, x - 5 * u, y + 4 * u, x + 4 * u, y + 7 * u, -0.0006f, cloud);
		if (code == 1) {
			for (int i = -1; i <= 1; i++) rect(vc, e, x + i * 5 * u, y - 7 * u, x + (i * 5 + 1.5f) * u, y - 3 * u, -0.0006f, 0x5CA8FF);
		} else {
			rect(vc, e, x, y - 4 * u, x + 2 * u, y - u, -0.0004f, 0xFFD84A);
			rect(vc, e, x - 2 * u, y - 5 * u, x + u, y - 3 * u, -0.0004f, 0xFFD84A);
			rect(vc, e, x - 2 * u, y - 9 * u, x, y - 5 * u, -0.0004f, 0xFFD84A);
		}
	}

	/** A clock hand or tick from distance `from` to `to`, turned `degrees` clockwise from 12. */
	private static void bar(VertexConsumer vc, MatrixStack matrices, float degrees, float from, float to, float width, float z, int rgb) {
		matrices.push();
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-degrees));   // +z faces the viewer, so clockwise is negative
		rect(vc, matrices.peek(), -width / 2, from, width / 2, to, z, rgb);
		matrices.pop();
	}

	private static void rect(VertexConsumer vc, MatrixStack.Entry e, float x0, float y0, float x1, float y1, float z, int rgb) {
		int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
		int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
		float[][] v = {{x0, y0, 0, 1}, {x1, y0, 1, 1}, {x1, y1, 1, 0}, {x0, y1, 0, 0}};
		for (float[] p : v) {
			vc.vertex(e.getPositionMatrix(), p[0], p[1], z).color(r, g, b, 255).texture(p[2], p[3])
				.overlay(net.minecraft.client.render.OverlayTexture.DEFAULT_UV).light(light).normal(e.getNormalMatrix(), 0, 0, 1).next();
		}
	}

	/** Text centred at x, its upper edge at `top`. */
	private void line(MatrixStack matrices, VertexConsumerProvider vertexConsumers, String text, double top, double x, float scale, int color) {
		matrices.push();
		matrices.translate(x, top, 0.0005);
		matrices.scale(scale, -scale, scale);
		textRenderer.draw(text, -textRenderer.getWidth(text) / 2f, 0f, color, false, matrices.peek().getPositionMatrix(),
			vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
		matrices.pop();
	}
}
