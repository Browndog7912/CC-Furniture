package com.ccfurniture.client;

import com.ccfurniture.block.TableMarkerBlock;
import com.ccfurniture.block.TableScreenBlock;
import com.ccfurniture.blockentity.CounterScreenBlockEntity;
import com.ccfurniture.blockentity.TableScreenBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** "TABLE n" and what is happening with the table's orders. */
public class TableScreenRenderer<T extends TableScreenBlockEntity> implements BlockEntityRenderer<T> {
	private final TextRenderer textRenderer;

	public TableScreenRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
	}

	@Override
	public void render(T be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		if (!(state.getBlock() instanceof TableScreenBlock)) return;

		String title;
		String status;
		int color;
		if (be instanceof CounterScreenBlockEntity counter) {
			title = counter.isPos() ? "POS" : "ORDER";
			status = !be.isLinked() ? "NOT LINKED" : counter.isPos() ? "REGISTER" : "TAP TO ORDER";
			color = be.isLinked() ? 0x40E0FF : 0xFF5A4A;
		} else if (!be.isLinked()) {
			title = "TABLE";
			status = "NOT LINKED";
			color = 0xFF5A4A;
		} else {
			title = "TABLE " + be.getNumber();
			switch (be.getStatus()) {
				case TableScreenBlockEntity.WAITING -> { status = "WAITING"; color = 0xFFC040; }
				case TableScreenBlockEntity.COOKING -> { status = "COOKING"; color = 0xFF8A30; }
				case TableScreenBlockEntity.READY -> { status = "READY!"; color = 0x3CFF5A; }
				default -> { status = "TAP TO ORDER"; color = 0x40E0FF; }
			}
		}

		if (state.getBlock() instanceof TableMarkerBlock) {
			// a sign read from both sides, its faces at z = 7 and z = 9; no "tap to order"
			if (be.isLinked() && be.getStatus() == TableScreenBlockEntity.NONE) status = "";
			for (int turn = 0; turn < 360; turn += 180) {
				matrices.push();
				matrices.translate(0.5, 0.5, 0.5);
				matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(turn - state.get(TableScreenBlock.FACING).asRotation()));
				matrices.translate(0.0, 0.0, 1.0 / 16.0 + 0.002);
				line(matrices, vertexConsumers, title, 0.15, 0.011f, 0xFFFFFF);
				line(matrices, vertexConsumers, status, 0.03, 0.0072f, color);
				matrices.pop();
			}
			return;
		}

		matrices.push();
		matrices.translate(0.5, 0.5, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.get(TableScreenBlock.FACING).asRotation()));
		// the screen's face is at z = 6.5 px of a north-facing model
		matrices.translate(0.0, 0.0, (8.0 - 6.5) / 16.0 + 0.002);
		line(matrices, vertexConsumers, title, 0.15, 0.011f, 0xFFFFFF);
		line(matrices, vertexConsumers, status, 0.03, 0.0072f, color);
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
