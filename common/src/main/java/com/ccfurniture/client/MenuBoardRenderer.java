package com.ccfurniture.client;

import com.ccfurniture.block.MenuBoardBlock;
import com.ccfurniture.blockentity.MenuBoardBlockEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
//#if NEOFORGE
import net.minecraft.util.math.Box;
//#endif
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Draws the menu across joined boards. The connected boards are cut into rectangles and the top left block of each
 * draws it. A menu that doesn't fit is shown in pages that turn every five seconds.
 */
public class MenuBoardRenderer implements BlockEntityRenderer<MenuBoardBlockEntity> {
	private static final int MAX_WIDTH = 8, MAX_HEIGHT = 6, MAX_BOARDS = 200;
	/** Canvas pixels per block, and the sizes of things on the canvas. */
	private static final int PIXELS = 128, TOP = 20, BOTTOM = 11, ROW = 13;

	/** One line of the menu: a category heading, or a dish. */
	private record Line(int category, MenuBoardBlockEntity.Dish dish) {}

	private record Cell(int col, int row) {}

	private final TextRenderer textRenderer;
	private final ItemRenderer itemRenderer;

	public MenuBoardRenderer(BlockEntityRendererFactory.Context ctx) {
		this.textRenderer = ctx.getTextRenderer();
		this.itemRenderer = ctx.getItemRenderer();
	}

	@Override
	public boolean rendersOutsideBoundingBox(MenuBoardBlockEntity be) { return true; }

//#if NEOFORGE
	@Override
	public Box getRenderBoundingBox(MenuBoardBlockEntity be) { return new Box(be.getPos()).expand(MAX_WIDTH); }
//#endif

	/** Finds the rectangle this board is the top left of (width 0 if none), and the board whose menu it shows. */
	private void layout(MenuBoardBlockEntity be, World world, Direction facing) {
		Direction right = facing.rotateYCounterclockwise();
		BlockPos start = be.getPos();
		Set<Cell> found = new HashSet<>();
		List<Cell> queue = new ArrayList<>();
		queue.add(new Cell(0, 0));
		found.add(queue.get(0));
		for (int i = 0; i < queue.size() && queue.size() < MAX_BOARDS; i++) {
			Cell c = queue.get(i);
			for (Cell next : new Cell[]{new Cell(c.col + 1, c.row), new Cell(c.col - 1, c.row),
				new Cell(c.col, c.row + 1), new Cell(c.col, c.row - 1)}) {
				if (found.contains(next)) continue;
				BlockState state = world.getBlockState(start.offset(right, next.col).down(next.row));
				if (!(state.getBlock() instanceof MenuBoardBlock) || state.get(MenuBoardBlock.FACING) != facing) continue;
				found.add(next);
				queue.add(next);
			}
		}
		queue.sort(Comparator.<Cell>comparingInt(Cell::row).thenComparingInt(Cell::col));

		be.layoutSource = null;
		for (Cell c : queue) {
			if (world.getBlockEntity(start.offset(right, c.col).down(c.row)) instanceof MenuBoardBlockEntity board && board.isLinked()) {
				be.layoutSource = board;
				break;
			}
		}

		be.layoutWidth = 0;
		be.layoutHeight = 0;
		Set<Cell> free = new HashSet<>(found);
		for (Cell c : queue) {
			if (!free.contains(c)) continue;
			int width = 1, height = 1;
			while (width < MAX_WIDTH && free.contains(new Cell(c.col + width, c.row))) width++;
			while (height < MAX_HEIGHT && rowFree(free, c.col, c.row + height, width)) height++;
			for (int x = 0; x < width; x++) for (int y = 0; y < height; y++) free.remove(new Cell(c.col + x, c.row + y));
			if (c.col == 0 && c.row == 0) {
				be.layoutWidth = width;
				be.layoutHeight = height;
				return;
			}
		}
	}

	private static boolean rowFree(Set<Cell> free, int col, int row, int width) {
		for (int x = 0; x < width; x++) if (!free.contains(new Cell(col + x, row))) return false;
		return true;
	}

	/** The menu by category, each with a heading, which never ends a column. */
	private static List<Line> lines(List<MenuBoardBlockEntity.Dish> dishes, int rows) {
		List<Line> lines = new ArrayList<>();
		for (int category = 0; category < 4; category++) {
			boolean headed = false;
			for (MenuBoardBlockEntity.Dish dish : dishes) {
				if (dish.category() != category) continue;
				if (!headed) {
					if (lines.size() % rows == rows - 1) lines.add(new Line(-1, null));
					lines.add(new Line(category, null));
					headed = true;
				}
				lines.add(new Line(category, dish));
			}
		}
		return lines;
	}

	@Override
	public void render(MenuBoardBlockEntity be, float tickDelta, MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers, int light, int overlay) {
		BlockState state = be.getCachedState();
		World world = be.getWorld();
		if (world == null || !(state.getBlock() instanceof MenuBoardBlock)) return;
		Direction facing = state.get(MenuBoardBlock.FACING);
		// boards placed or broken nearby are noticed within half a second
		long time = world.getTime();
		if (be.layoutTime == Long.MIN_VALUE || Math.abs(time - be.layoutTime) >= 10) {
			layout(be, world, facing);
			be.layoutTime = time;
		}
		if (be.layoutWidth == 0) return;
		int width = be.layoutWidth * PIXELS, height = be.layoutHeight * PIXELS;

		matrices.push();
		matrices.translate(0.5, 0.5, 0.5);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-facing.asRotation()));
		// from the block's centre to the top left corner of the board's face (z = 14 px of a north-facing model)
		matrices.translate(-0.5, 0.5, -6.0 / 16.0 + 0.003);
		matrices.scale(1f / PIXELS, -1f / PIXELS, 1f / PIXELS);

		String title = Text.translatable("gui.cc_furniture.board.title").getString();
		matrices.push();
		matrices.translate(width / 2f, 5, 0);
		matrices.scale(1.5f, 1.5f, 1);
		text(matrices, vertexConsumers, title, -textRenderer.getWidth(title) / 2f, 0, 0xFFD040);
		matrices.pop();

		MenuBoardBlockEntity source = be.layoutSource;
		if (source == null || source.dishes().isEmpty()) {
			String note = Text.translatable("gui.cc_furniture.board." + (source == null ? "not_linked" : "empty")).getString();
			note = textRenderer.trimToWidth(note, width - 8);
			text(matrices, vertexConsumers, note, (width - textRenderer.getWidth(note)) / 2f, height / 2f - 4, 0xC0C0C0);
			matrices.pop();
			return;
		}

		int rows = (height - TOP - BOTTOM) / ROW;
		int perPage = rows * be.layoutWidth;
		List<Line> lines = lines(source.dishes(), rows);
		int pages = Math.max(1, (lines.size() + perPage - 1) / perPage);
		int page = (int) (time / 100 % pages);
		for (int i = 0; i < perPage && page * perPage + i < lines.size(); i++) {
			Line line = lines.get(page * perPage + i);
			if (line.category() < 0) continue;
			int x = i / rows * PIXELS + 4, y = TOP + i % rows * ROW;
			if (line.dish() == null) {
				text(matrices, vertexConsumers, Text.translatable("gui.cc_furniture.cat_" + line.category()).getString(), x, y + 3, 0x60C0FF);
				continue;
			}
			item(matrices, vertexConsumers, line.dish().stack(), x + 5, y + 6, 11, world, i);
			String price = String.valueOf(line.dish().price());
			int priceX = x + PIXELS - 18 - textRenderer.getWidth(price);
			String name = textRenderer.trimToWidth(line.dish().stack().getName().getString(), priceX - x - 16);
			text(matrices, vertexConsumers, name, x + 13, y + 2, 0xFFFFFF);
			text(matrices, vertexConsumers, price, priceX, y + 2, 0xFFE04A);
			item(matrices, vertexConsumers, source.currency(), x + PIXELS - 12, y + 6, 8, world, i);
		}
		if (pages > 1) {
			String number = (page + 1) + " / " + pages;
			text(matrices, vertexConsumers, number, (width - textRenderer.getWidth(number)) / 2f, height - 10, 0x909090);
		}
		matrices.pop();
	}

	private void text(MatrixStack matrices, VertexConsumerProvider vertexConsumers, String text, float x, float y, int color) {
		textRenderer.draw(text, x, y, color, false, matrices.peek().getPositionMatrix(), vertexConsumers,
			TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
	}

	/** An item icon centred on (x, y), pressed nearly flat against the board. */
	private void item(MatrixStack matrices, VertexConsumerProvider vertexConsumers, ItemStack stack, float x, float y,
	                  float size, World world, int seed) {
		if (stack.isEmpty()) return;
		matrices.push();
		matrices.translate(x, y, 0.5f);
		matrices.scale(size, -size, 0.05f);
		itemRenderer.renderItem(stack, ModelTransformationMode.GUI, LightmapTextureManager.MAX_LIGHT_COORDINATE,
			net.minecraft.client.render.OverlayTexture.DEFAULT_UV, matrices, vertexConsumers, world, seed);
		matrices.pop();
	}
}
