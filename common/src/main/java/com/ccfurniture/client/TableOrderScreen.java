package com.ccfurniture.client;

import com.ccfurniture.blockentity.TableScreenBlockEntity;
import com.ccfurniture.screen.TableOrderScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * The ordering screen of a table screen and a POS terminal: food cards, category tabs, today's pick, a basket and message boxes.
 * Everything is drawn here (no texture); the handler tells it what to show.
 */
public class TableOrderScreen extends HandledScreen<TableOrderScreenHandler> {
	private static final int W = 340, H = 212;
	private static final int PANEL = 0xFFBCD8EB, OUTER = 0xFF14141C, CARD = 0xFF2A2A30, BAR = 0xFF0A0A0A;
	private static final int RED = 0xFFC0392B, RED_HOVER = 0xFFD84B3B, GREY = 0xFF6F7780, GREY_HOVER = 0xFF858E97;
	private static final int YELLOW = 0xFFFFE04A, WHITE = 0xFFFFFFFF, BOX = 0xFFF2F6FA, BOX_EDGE = 0xFF7C93A8;
	private static final int POS_PANEL = 0xFFFFFFFF, BLACK = 0xFF000000, BLACK_HOVER = 0xFF3A3A3A;
	private static final int TAB_ON = 0xFFE8D060, TAB_OFF = 0xFFEEF3F7;

	private static final int CARD_W = 78, CARD_H = 44;
	private static final int[] TAB_W = {46, 28, 32, 34, 28, 36, 38};
	private static final String[] TAB_KEY = {"recommended", "price", "entree", "drinks", "sides", "dessert", "basket"};

	private static final int DIALOG_NONE = 0, DIALOG_ADD = 1, DIALOG_CHECKOUT = 2;
	private static final int OVERLAY_NONE = 0, OVERLAY_HELP = 1, OVERLAY_WATCH = 2;

	private int dialog = DIALOG_NONE;
	private int dialogDish = -1;
	private ItemStack dialogStack = ItemStack.EMPTY;
	private int overlay = OVERLAY_NONE;

	public TableOrderScreen(TableOrderScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = W;
		this.backgroundHeight = H;
	}

	// ---- layout (window-relative) ----
	private boolean pos() { return handler.mode() == TableOrderScreenHandler.MODE_POS; }
	/** "Table 3" or "Pickup", for the POS. */
	private String targetName() {
		return (handler.table() == 0 ? Text.translatable("gui.cc_furniture.pos.pickup")
			: Text.translatable("gui.cc_furniture.kitchen.table", handler.table())).getString();
	}

	/** The main button colour: black on the POS, red on a table screen. */
	private int accent(boolean hover) {
		if (pos()) return hover ? BLACK_HOVER : BLACK;
		return hover ? RED_HOVER : RED;
	}

	private static int cardX(int card) { return 9 + (card % 3) * 82; }
	private static int cardY(int card) { return 10 + (card / 3) * 48; }

	private boolean in(double mx, double my, int rx, int ry, int w, int h) {
		return mx >= x + rx && mx < x + rx + w && my >= y + ry && my < y + ry + h;
	}

	private int tabLeft(int tab) {
		int left = 9;
		for (int i = 0; i < tab; i++) left += TAB_W[i];
		return left;
	}

	// ---- input ----
	@Override
	public boolean mouseClicked(double mx, double my, int mouseButton) {
		if (mouseButton != 0 && mouseButton != 1) return false;
		if (dialog != DIALOG_NONE) {
			int bx = width / 2 - 90, by = height / 2 - 50;
			if (mx >= bx + 14 && mx < bx + 14 + 68 && my >= by + 62 && my < by + 62 + 26) {
				if (dialog == DIALOG_ADD) click(TableOrderScreenHandler.ADD + dialogDish);
				else click(TableOrderScreenHandler.CHECKOUT);
				dialog = DIALOG_NONE;
			} else if (mx >= bx + 98 && mx < bx + 98 + 68 && my >= by + 62 && my < by + 62 + 26) {
				dialog = DIALOG_NONE;
			}
			return true;
		}
		int tab = handler.tab();
		// tabs
		for (int i = 0; i < TableOrderScreenHandler.TABS; i++) {
			if (in(mx, my, tabLeft(i), 188, TAB_W[i], 18)) {
				overlay = OVERLAY_NONE;
				click(TableOrderScreenHandler.TAB + i);
				return true;
			}
		}
		// the right-hand column
		if (!pos() && in(mx, my, 258, 141, 36, 17)) { click(TableOrderScreenHandler.STAFF); return true; }
		if (pos() ? in(mx, my, 258, 141, 74, 17) : in(mx, my, 296, 141, 36, 17)) { overlay = overlay == OVERLAY_HELP ? OVERLAY_NONE : OVERLAY_HELP; return true; }
		if (pos() && in(mx, my, 258, 163, 74, 16)) {
			if (in(mx, my, 258, 163, 16, 16)) click(TableOrderScreenHandler.TARGET_PREV);
			else if (in(mx, my, 316, 163, 16, 16)) click(TableOrderScreenHandler.TARGET_NEXT);
			return true;
		}
		if (in(mx, my, 258, 163, 74, 16)) { overlay = overlay == OVERLAY_WATCH ? OVERLAY_NONE : OVERLAY_WATCH; return true; }
		if (in(mx, my, 258, 183, 74, 25)) {
			if (handler.plates() > 0) dialog = DIALOG_CHECKOUT;
			else click(TableOrderScreenHandler.CHECKOUT); // the server explains that the basket is empty
			return true;
		}
		if (overlay != OVERLAY_NONE) {
			overlay = OVERLAY_NONE; // any click inside the card area closes the overlay
			return true;
		}
		if (in(mx, my, 258, 42, 74, 95) && handler.pickDish() >= 0 && tab != TableOrderScreenHandler.BASKET_TAB) {
			ask(handler.pickDish(), handler.pickStack());
			return true;
		}
		// the cards
		for (int c = 0; c < TableOrderScreenHandler.CARDS; c++) {
			int dish = handler.cardDish(c);
			if (dish < 0 || !in(mx, my, cardX(c), cardY(c), CARD_W, CARD_H)) continue;
			if (tab == TableOrderScreenHandler.BASKET_TAB) click(TableOrderScreenHandler.REMOVE + dish);
			else if (mouseButton == 1) click(TableOrderScreenHandler.REMOVE + dish);
			else ask(dish, handler.cardStack(c));
			return true;
		}
		if (in(mx, my, 45, 150, 50, 14)) { click(TableOrderScreenHandler.PREV); return true; }
		if (in(mx, my, 165, 150, 50, 14)) { click(TableOrderScreenHandler.NEXT); return true; }
		if (tab == TableOrderScreenHandler.BASKET_TAB && in(mx, my, 222, 150, 30, 14)) {
			click(TableOrderScreenHandler.CLEAR);
			return true;
		}
		return true;
	}

	private void ask(int dish, ItemStack stack) {
		dialog = DIALOG_ADD;
		dialogDish = dish;
		dialogStack = stack.copy();
	}

	private void click(int id) {
		Clicks.send(handler.syncId, id);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == 256 && (dialog != DIALOG_NONE || overlay != OVERLAY_NONE)) { // escape closes the box first
			dialog = DIALOG_NONE;
			overlay = OVERLAY_NONE;
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) { return false; }

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) { return false; }

	// ---- drawing ----
	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {}

	private void item(DrawContext c, ItemStack stack, float px, float py, float scale) {
		if (stack.isEmpty()) return;
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(px, py, 0);
		m.scale(scale, scale, 1);
		c.drawItem(stack, 0, 0);
		m.pop();
	}

	private void textC(DrawContext c, String s, float cx, float ty, float scale, int color, boolean shadow) {
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(cx, ty, 0);
		m.scale(scale, scale, 1);
		c.drawText(textRenderer, s, -textRenderer.getWidth(s) / 2, 0, color, shadow);
		m.pop();
	}

	/** Centred text that shrinks to fit. */
	private void textFit(DrawContext c, String s, float cx, float ty, float scale, float maxWidth, int color, boolean shadow) {
		float w = textRenderer.getWidth(s) * scale;
		textC(c, s, cx, ty, w > maxWidth ? scale * maxWidth / w : scale, color, shadow);
	}

	private void textL(DrawContext c, String s, float lx, float ty, float scale, int color, boolean shadow) {
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(lx, ty, 0);
		m.scale(scale, scale, 1);
		c.drawText(textRenderer, s, 0, 0, color, shadow);
		m.pop();
	}

	private void box(DrawContext c, int rx, int ry, int w, int h, int fill, int edge) {
		c.fill(x + rx, y + ry, x + rx + w, y + ry + h, edge);
		c.fill(x + rx + 1, y + ry + 1, x + rx + w - 1, y + ry + h - 1, fill);
	}

	private void button(DrawContext c, int rx, int ry, int w, int h, boolean red, String label, float scale, int mx, int my) {
		boolean hover = in(mx, my, rx, ry, w, h) && dialog == DIALOG_NONE;
		c.fill(x + rx, y + ry, x + rx + w, y + ry + h, red ? accent(hover) : (hover ? GREY_HOVER : GREY));
		textFit(c, label, x + rx + w / 2f, y + ry + (h - 8 * scale) / 2f + 0.5f, scale, w - 4, WHITE, true);
	}

	private String currencyName() {
		ItemStack currency = handler.currencyStack();
		return currency.isEmpty() ? "" : currency.getName().getString();
	}

	/** "3" followed by a small currency icon. */
	private void price(DrawContext c, int amount, float lx, float ty, int color) {
		String s = String.valueOf(amount);
		textL(c, s, lx, ty, 1.0f, color, true);
		item(c, handler.currencyStack(), lx + textRenderer.getWidth(s) + 1, ty - 1, 0.6f);
	}

	@Override
	public void render(DrawContext c, int mx, int my, float delta) {
//#if MC >= 12002
		renderBackground(c, mx, my, delta);
//#else
		renderBackground(c);
//#endif
		int hx = dialog == DIALOG_NONE ? mx : -1000, hy = dialog == DIALOG_NONE ? my : -1000;

		c.fill(x - 3, y - 3, x + W + 3, y + H + 3, OUTER);
		c.fill(x, y, x + W, y + H, pos() ? POS_PANEL : PANEL);
		int tab = handler.tab();
		boolean basket = tab == TableOrderScreenHandler.BASKET_TAB;
		ItemStack hovered = ItemStack.EMPTY;

		if (!handler.linked()) {
			textC(c, Text.translatable("gui.cc_furniture.table.not_linked").getString(), x + 130, y + 90, 1.2f, 0xFF204060, false);
		} else if (overlay == OVERLAY_HELP) {
			drawHelp(c);
		} else if (overlay == OVERLAY_WATCH) {
			drawWatch(c);
		} else {
			// cards
			for (int card = 0; card < TableOrderScreenHandler.CARDS; card++) {
				int cx = x + cardX(card), cy = y + cardY(card);
				c.fill(cx, cy, cx + CARD_W, cy + CARD_H, CARD);
				c.fill(cx, cy + CARD_H - 12, cx + CARD_W, cy + CARD_H, BAR);
				int dish = handler.cardDish(card);
				if (dish < 0) continue;
				ItemStack stack = handler.cardStack(card);
				item(c, stack, cx + 40, cy + 1, 2.0f);
				price(c, handler.cardPrice(card), cx + 4, cy + 21, YELLOW);
				textFit(c, stack.getName().getString(), cx + CARD_W / 2f, cy + CARD_H - 10, 1.0f, CARD_W - 6, WHITE, false);
				int qty = handler.cardQty(card);
				if (qty > 0) {
					c.fill(cx + CARD_W - 20, cy + 3, cx + CARD_W - 3, cy + 13, 0xFF2FA84F);
					textC(c, "x" + qty, cx + CARD_W - 11.5f, cy + 4, 0.9f, WHITE, false);
				}
				if (in(hx, hy, cardX(card), cardY(card), CARD_W, CARD_H)) {
					c.drawBorder(cx, cy, CARD_W, CARD_H, YELLOW);
					hovered = stack;
				}
			}
			if (handler.cardDish(0) < 0) {
				textC(c, Text.translatable(basket ? "gui.cc_furniture.table.basket_empty" : "gui.cc_furniture.table.no_dishes").getString(),
					x + 130, y + 60, 1.0f, 0xFF204060, false);
			}
			// back / page / next
			button(c, 45, 150, 50, 14, true, Text.translatable("gui.cc_furniture.table.back").getString(), 1.0f, hx, hy);
			button(c, 165, 150, 50, 14, true, Text.translatable("gui.cc_furniture.table.next").getString(), 1.0f, hx, hy);
			textC(c, (handler.page() + 1) + " / " + handler.pages(), x + 130, y + 154, 1.0f, 0xFF203040, false);
			if (basket) button(c, 222, 150, 30, 14, false, Text.translatable("gui.cc_furniture.table.clear").getString(), 0.9f, hx, hy);
		}

		// tabs
		for (int i = 0; i < TableOrderScreenHandler.TABS; i++) {
			int left = tabLeft(i);
			boolean on = i == tab && overlay == OVERLAY_NONE;
			box(c, left, 188, TAB_W[i], 18, on ? TAB_ON : TAB_OFF, BOX_EDGE);
			textFit(c, Text.translatable("gui.cc_furniture.table.tab_" + TAB_KEY[i]).getString(), x + left + TAB_W[i] / 2f, y + 194,
				0.8f, TAB_W[i] - 4, 0xFF203040, false);
		}

		drawSidebar(c, hx, hy);

		if (!hovered.isEmpty()) c.drawItemTooltip(textRenderer, hovered, mx, my);

		if (dialog != DIALOG_NONE) drawDialog(c, mx, my);
	}

	private void drawSidebar(DrawContext c, int mx, int my) {
		int right = 258;
		// plates and total
		box(c, right, 10, 36, 27, BOX, BOX_EDGE);
		box(c, right + 38, 10, 36, 27, BOX, BOX_EDGE);
		textC(c, Text.translatable("gui.cc_furniture.table.plates").getString(), x + right + 18, y + 13, 0.8f, 0xFF203040, false);
		textC(c, String.valueOf(handler.plates()), x + right + 18, y + 23, 1.4f, 0xFF101820, false);
		textC(c, Text.translatable("gui.cc_furniture.table.total").getString(), x + right + 56, y + 13, 0.8f, 0xFF203040, false);
		textC(c, String.valueOf(handler.total()), x + right + 56, y + 23, 1.4f, 0xFFC0392B, false);

		// today's pick
		box(c, right, 42, 74, 95, 0xFF1B1411, BOX_EDGE);
		textFit(c, Text.translatable("gui.cc_furniture.table.pick").getString(), x + right + 37, y + 46, 1.0f, 68, YELLOW, false);
		ItemStack pick = handler.pickStack();
		if (pick.isEmpty()) {
			textFit(c, Text.translatable("gui.cc_furniture.table.no_pick").getString(), x + right + 37, y + 85, 0.9f, 68, 0xFF9A8A7A, false);
		} else {
			c.fill(x + right + 5, y + 57, x + right + 69, y + 109, 0xFF3A2C24);
			item(c, pick, x + right + 13, y + 59, 3.0f);
			textFit(c, pick.getName().getString(), x + right + 37, y + 112, 0.9f, 68, WHITE, false);
			textC(c, Text.translatable("gui.cc_furniture.table.in_season").getString(), x + right + 37, y + 122, 0.9f, YELLOW, false);
			String label = Text.translatable("gui.cc_furniture.table.food_price").getString();
			float lw = textRenderer.getWidth(label) * 0.8f + 4 + textRenderer.getWidth(String.valueOf(handler.pickPrice())) * 0.8f + 6;
			float lx = x + right + 37 - lw / 2f;
			textL(c, label, lx, y + 130, 0.8f, WHITE, false);
			float nx = lx + textRenderer.getWidth(label) * 0.8f + 4;
			textL(c, String.valueOf(handler.pickPrice()), nx, y + 130, 0.8f, WHITE, false);
			item(c, handler.currencyStack(), nx + textRenderer.getWidth(String.valueOf(handler.pickPrice())) * 0.8f + 1, y + 129, 0.5f);
		}

		String help = Text.translatable("gui.cc_furniture.table.help").getString();
		if (pos()) {
			button(c, right, 141, 74, 17, false, help, 1.0f, mx, my);
			button(c, right, 163, 16, 16, false, "<", 1.0f, mx, my);
			button(c, right + 58, 163, 16, 16, false, ">", 1.0f, mx, my);
			textFit(c, targetName(), x + right + 37, y + 167, 1.0f, 40, 0xFF101820, false);
		} else {
			button(c, right, 141, 36, 17, false, Text.translatable("gui.cc_furniture.table.staff").getString(), 1.0f, mx, my);
			button(c, right + 38, 141, 36, 17, false, help, 1.0f, mx, my);
			button(c, right, 163, 74, 16, false, Text.translatable("gui.cc_furniture.table.watch").getString(), 1.0f, mx, my);
		}

		boolean hover = in(mx, my, right, 183, 74, 25);
		c.fill(x + right, y + 183, x + right + 74, y + 208, accent(hover));
		textC(c, Text.translatable(pos() ? "gui.cc_furniture.pos.charge" : "gui.cc_furniture.table.checkout").getString(), x + right + 37, y + 187, 1.2f, WHITE, true);
		textFit(c, handler.total() + " " + currencyName(), x + right + 37, y + 199, 0.8f, 68, 0xFFFFE9A0, false);
	}

	private void drawHelp(DrawContext c) {
		box(c, 9, 10, 242, 170, BOX, BOX_EDGE);
		textC(c, Text.translatable("gui.cc_furniture.table.help").getString(), x + 130, y + 16, 1.3f, 0xFF203040, false);
		for (int i = 1; i <= 6; i++) {
			String prefix = pos() ? "pos" : "table";
			String line = Text.translatable("gui.cc_furniture." + prefix + ".help_" + i).getString();
			textL(c, line, x + 16, y + 34 + (i - 1) * 22, 0.85f, 0xFF203040, false);
		}
	}

	private void drawWatch(DrawContext c) {
		box(c, 9, 10, 242, 170, BOX, BOX_EDGE);
		textC(c, Text.translatable("gui.cc_furniture.table.watch").getString(), x + 130, y + 16, 1.3f, 0xFF203040, false);
		boolean any = false;
		for (int i = 0; i < TableOrderScreenHandler.ORDERS; i++) {
			int status = handler.orderStatus(i);
			if (status == 0) continue;
			any = true;
			int top = 38 + i * 38;
			int color = status == TableScreenBlockEntity.READY ? 0xFF2F6B3C
				: status == TableScreenBlockEntity.COOKING ? 0xFF8A5A00 : 0xFF6B3A3A;
			c.fill(x + 16, y + top, x + 244, y + top + 32, color);
			String key = status == TableScreenBlockEntity.READY ? "ready"
				: status == TableScreenBlockEntity.COOKING ? "cooking" : "waiting";
			textL(c, Text.translatable("gui.cc_furniture.table.order_n", i + 1, handler.orderPlates(i)).getString(), x + 22, y + top + 5, 1.0f, WHITE, true);
			textL(c, Text.translatable("gui.cc_furniture.table.status_" + key).getString(), x + 22, y + top + 18, 1.0f, YELLOW, true);
			int age = handler.orderAge(i);
			textL(c, String.format("%d:%02d", age / 60, age % 60), x + 214, y + top + 5, 1.0f, 0xFFD0D0D0, false);
		}
		if (!any) textC(c, Text.translatable("gui.cc_furniture.table.status_none").getString(), x + 130, y + 90, 1.0f, 0xFF204060, false);
	}

	private void drawDialog(DrawContext c, int mx, int my) {
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(0, 0, 400); // above the item icons
		c.fill(0, 0, width, height, 0x99000000);
		int bx = width / 2 - 90, by = height / 2 - 50;
		c.fill(bx - 1, by - 1, bx + 181, by + 101, BOX_EDGE);
		c.fill(bx, by, bx + 180, by + 100, 0xFFFFFFFF);
		boolean add = dialog == DIALOG_ADD;
		textC(c, Text.translatable(add ? "gui.cc_furniture.table.order_this"
			: pos() ? "gui.cc_furniture.pos.charge_now" : "gui.cc_furniture.table.check_out_now").getString(),
			bx + 90, by + 8, 1.6f, 0xFF101820, false);
		String line = add ? dialogStack.getName().getString()
			: handler.total() + " " + currencyName();
		textFit(c, line, bx + 90, by + 36, 1.1f, 168, 0xFF101820, false);
		if (!add) {
			textC(c, Text.translatable("gui.cc_furniture.table.plates_count", handler.plates()).getString()
				+ (pos() ? " - " + targetName() : ""), bx + 90, by + 48, 0.9f, 0xFF506070, false);
		}
		boolean yes = mx >= bx + 14 && mx < bx + 82 && my >= by + 62 && my < by + 88;
		boolean no = mx >= bx + 98 && mx < bx + 166 && my >= by + 62 && my < by + 88;
		c.fill(bx + 14, by + 62, bx + 82, by + 88, accent(yes));
		c.fill(bx + 98, by + 62, bx + 166, by + 88, no ? GREY_HOVER : GREY);
		textC(c, Text.translatable("gui.cc_furniture.table.yes").getString(), bx + 48, by + 70, 1.4f, WHITE, true);
		textC(c, Text.translatable("gui.cc_furniture.table.no").getString(), bx + 132, by + 70, 1.4f, WHITE, true);
		m.pop();
	}
}
