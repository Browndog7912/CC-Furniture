package com.ccfurniture.client;

import com.ccfurniture.block.KitchenHoodBlock;
import com.ccfurniture.blockentity.KitchenHoodBlockEntity;
import com.ccfurniture.util.ClockTime;
import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

/** Draws the time (source and 12/24 hour format from the hood's settings, blinking colon) on the hood's screen. */
public class KitchenHoodRenderer implements BlockEntityRenderer<KitchenHoodBlockEntity> {
	private final TextRenderer textRenderer;

	public KitchenHoodRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(KitchenHoodBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		World world = be.getWorld();
		if (world == null) return;
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof KitchenHoodBlock)) return;
		Direction facing = state.get(KitchenHoodBlock.FACING);

		int minuteOfDay = be.minuteOfDay(world);
		boolean h24 = be.isTwentyFourHour();
		boolean colon = (world.getTime() / 10L) % 2L == 0L;
		String suffix = h24 ? "" : " " + ClockTime.meridiem(minuteOfDay);
		String full = ClockTime.format(minuteOfDay, h24) + suffix;
		String text = colon ? full : full.replace(':', ' ');

		matrices.push();
		matrices.translate(0.5, 0.5, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
		// screen centre: 2px above the block's bottom. The plate's front face is at z = 0.5 px of the north-facing
		// model, i.e. 7.5/16 in front of the block centre; the text goes a hair further out so it isn't hidden.
		matrices.translate(0.0, -0.375, 7.5 / 16.0 + 0.003);
		// shrink to fit the 10 px wide screen when the text is long (12 hour mode)
		float width = textRenderer.getWidth(full);
		float scale = Math.min(0.018f, 0.58f / width);
		matrices.scale(scale, -scale, scale);
		textRenderer.draw(text, -width / 2f, -4f, 0x55FF55, false, matrices.peek().getPositionMatrix(),
			vertexConsumers, TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
		matrices.pop();
	}
}
