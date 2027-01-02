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
 * The self-service ordering tablet: a dark screen with six large cards, arrows at the sides, the categories and
 * Check Out along the bottom, and Help and Cart at the top. Table or pickup is chosen in the check-out box.
 */
public class KioskOrderScreen extends HandledScreen<TableOrderScreenHandler> {
	private static final int W = 304, H = 201;
	private static final int BACK = 0xFF0F1012, BAR = 0xFF1C1C1C, LINE = 0xFF000000, CARD = 0xFFD6D9D2;
	private static final int BLUE = 0xFF3E48CC, BLUE_HOVER = 0xFF5660E0, GREY = 0xFF33373E, GREY_HOVER = 0xFF474C55;
	private static final int WHITE = 0xFFFFFFFF, DARK = 0xFF101418, SOFT = 0xFFB8BCC4;

	private static final int CARD_W = 83, CARD_H = 72;
	// Entree, Drinks, Sides, Desserts, All
	private static final int[] TABS = {2, 3, 4, 5, 0};
	private static final String[] TAB_KEY = {"entree", "drinks", "sides", "dessert", "all"};
	private static final int[] TAB_X = {3, 53, 99, 150, 201}, TAB_W = {50, 44, 48, 49, 31};
	private static final int CHECK_X = 245, CHECK_W = 56;

	// the pop-up box (window-relative)
	private static final int BOX_X = 52, BOX_Y = 40, BOX_W = 200, BOX_H = 118;

	private static final int DIALOG_NONE = 0, DIALOG_ADD = 1, DIALOG_CHECKOUT = 2;

	private int dialog = DIALOG_NONE;
	private int dialogDish = -1;
	private ItemStack dialogStack = ItemStack.EMPTY;
	private boolean help;

	public KioskOrderScreen(TableOrderScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = W;
		this.backgroundHeight = H;
	}

	private static int cardX(int card) { return 23 + (card % 3) * 87; }
	private static int cardY(int card) { return 21 + (card / 3) * 76; }

	private boolean in(double mx, double my, int rx, int ry, int w, int h) {
		return mx >= x + rx && mx < x + rx + w && my >= y + ry && my < y + ry + h;
	}

	private boolean inCart() { return handler.tab() == TableOrderScreenHandler.BASKET_TAB; }

	private void click(int id) {
		Clicks.send(handler.syncId, id);
	}

	// ---- input ----
	@Override
	public boolean mouseClicked(double mx, double my, int mouseButton) {
		if (mouseButton != 0 && mouseButton != 1) return false;
		if (dialog != DIALOG_NONE) {
			if (dialog == DIALOG_CHECKOUT && in(mx, my, BOX_X + 20, BOX_Y + 56, 20, 18)) {
				click(TableOrderScreenHandler.TARGET_PREV);
			} else if (dialog == DIALOG_CHECKOUT && in(mx, my, BOX_X + BOX_W - 40, BOX_Y + 56, 20, 18)) {
				click(TableOrderScreenHandler.TARGET_NEXT);
			} else if (in(mx, my, BOX_X + 20, BOX_Y + 84, 70, 24)) {
				click(dialog == DIALOG_ADD ? TableOrderScreenHandler.ADD + dialogDish : TableOrderScreenHandler.CHECKOUT);
				dialog = DIALOG_NONE;
			} else if (in(mx, my, BOX_X + BOX_W - 90, BOX_Y + 84, 70, 24)) {
				dialog = DIALOG_NONE;
			}
			return true;
		}
		if (in(mx, my, 4, 3, 45, 14)) {
			help = !help;
			return true;
		}
		if (in(mx, my, 254, 3, 45, 14)) {
			help = false;
			click(TableOrderScreenHandler.TAB + TableOrderScreenHandler.BASKET_TAB);
			return true;
		}
		for (int i = 0; i < TABS.length; i++) {
			if (in(mx, my, TAB_X[i], 180, TAB_W[i], 21)) {
				help = false;
				click(TableOrderScreenHandler.TAB + TABS[i]);
				return true;
			}
		}
		if (in(mx, my, CHECK_X, 180, CHECK_W, 21)) {
			help = false;
			if (handler.plates() > 0) dialog = DIALOG_CHECKOUT;
			else click(TableOrderScreenHandler.CHECKOUT); // the server explains that the cart is empty
			return true;
		}
		if (help) {
			if (in(mx, my, 112, 146, 80, 18)) click(TableOrderScreenHandler.STAFF);
			else help = false;
			return true;
		}
		if (in(mx, my, 3, 80, 17, 29)) { click(TableOrderScreenHandler.PREV); return true; }
		if (in(mx, my, 284, 80, 17, 29)) { click(TableOrderScreenHandler.NEXT); return true; }
		for (int c = 0; c < TableOrderScreenHandler.CARDS; c++) {
			int dish = handler.cardDish(c);
			if (dish < 0 || !in(mx, my, cardX(c), cardY(c), CARD_W, CARD_H)) continue;
			if (inCart() || mouseButton == 1) {
				click(TableOrderScreenHandler.REMOVE + dish);
			} else {
				dialog = DIALOG_ADD;
				dialogDish = dish;
				dialogStack = handler.cardStack(c).copy();
			}
			return true;
		}
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == 256 && (dialog != DIALOG_NONE || help)) { // escape closes the box first
			dialog = DIALOG_NONE;
			help = false;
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

	private static String tr(String key, Object... args) {
		return Text.translatable("gui.cc_furniture." + key, args).getString();
	}

	/** Text centred on (cx, cy), shrunk if it is wider than maxWidth. Both are window-relative. */
	private void text(DrawContext c, String s, float cx, float cy, float scale, float maxWidth, int color) {
		float w = textRenderer.getWidth(s) * scale;
		if (w > maxWidth) scale *= maxWidth / w;
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(x + cx, y + cy - 4 * scale, 0);
		m.scale(scale, scale, 1);
		c.drawText(textRenderer, s, -textRenderer.getWidth(s) / 2, 0, color, false);
		m.pop();
	}

	private void item(DrawContext c, ItemStack stack, float rx, float ry, float scale) {
		if (stack.isEmpty()) return;
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(x + rx, y + ry, 0);
		m.scale(scale, scale, 1);
		c.drawItem(stack, 0, 0);
		m.pop();
	}

	private void rect(DrawContext c, int rx, int ry, int w, int h, int color) {
		c.fill(x + rx, y + ry, x + rx + w, y + ry + h, color);
	}

	private void button(DrawContext c, int rx, int ry, int w, int h, boolean blue, String label, int mx, int my) {
		boolean hover = in(mx, my, rx, ry, w, h);
		rect(c, rx, ry, w, h, blue ? (hover ? BLUE_HOVER : BLUE) : (hover ? GREY_HOVER : GREY));
		text(c, label, rx + w / 2f, ry + h / 2f, 1.0f, w - 4, WHITE);
	}

	@Override
	public void render(DrawContext c, int mx, int my, float delta) {
//#if MC >= 12002
		renderBackground(c, mx, my, delta);
//#else
		renderBackground(c);
//#endif
		// nothing behind a pop-up box lights up
		int hx = dialog == DIALOG_NONE ? mx : -1000, hy = dialog == DIALOG_NONE ? my : -1000;
		rect(c, 0, 0, W, H, BACK);
		button(c, 4, 3, 45, 14, false, tr("table.help"), hx, hy);
		button(c, 254, 3, 45, 14, true, tr("kiosk.cart", handler.plates()), hx, hy);
		String heading = !handler.linked() ? tr("table.not_linked")
			: inCart() && handler.plates() > 0 ? tr("kiosk.cart_total", handler.total(), currencyName())
			: tr("kiosk.title");
		text(c, heading, 152, 10, 1.0f, 196, WHITE);

		ItemStack hovered = ItemStack.EMPTY;
		if (help) {
			drawHelp(c, hx, hy);
		} else if (inCart() && handler.plates() == 0) {
			drawOrders(c);
		} else {
			hovered = drawCards(c, hx, hy);
		}

		rect(c, 0, 179, W, 1, LINE);
		rect(c, 0, 180, W, 21, BAR);
		for (int i = 0; i < TABS.length; i++) {
			boolean on = !help && handler.tab() == TABS[i];
			if (on) rect(c, TAB_X[i], 180, TAB_W[i], 21, BLUE);
			else if (in(hx, hy, TAB_X[i], 180, TAB_W[i], 21)) rect(c, TAB_X[i], 180, TAB_W[i], 21, GREY);
			text(c, tr("kiosk.tab_" + TAB_KEY[i]), TAB_X[i] + TAB_W[i] / 2f, 190.5f, 1.0f, TAB_W[i] - 2, WHITE);
		}
		if (in(hx, hy, CHECK_X, 180, CHECK_W, 21)) rect(c, CHECK_X, 180, CHECK_W, 21, GREY);
		text(c, tr("kiosk.check_out"), CHECK_X + CHECK_W / 2f, 190.5f, 1.0f, CHECK_W - 2, WHITE);

		if (!hovered.isEmpty()) c.drawItemTooltip(textRenderer, hovered, mx, my);
		if (dialog != DIALOG_NONE) drawDialog(c, mx, my);
	}

	/** @return the dish under the mouse, or empty */
	private ItemStack drawCards(DrawContext c, int mx, int my) {
		ItemStack hovered = ItemStack.EMPTY;
		button(c, 3, 80, 17, 29, true, "<", mx, my);
		button(c, 284, 80, 17, 29, true, ">", mx, my);
		for (int card = 0; card < TableOrderScreenHandler.CARDS; card++) {
			int cx = cardX(card), cy = cardY(card);
			rect(c, cx, cy, CARD_W, CARD_H, CARD);
			if (handler.cardDish(card) < 0) continue;
			ItemStack stack = handler.cardStack(card);
			item(c, stack, cx + (CARD_W - 40) / 2f, cy + 5, 2.5f);
			text(c, stack.getName().getString(), cx + CARD_W / 2f, cy + 53, 1.0f, CARD_W - 6, DARK);
			String price = String.valueOf(handler.cardPrice(card));
			float left = cx + (CARD_W - textRenderer.getWidth(price) - 11) / 2f;
			text(c, price, left + textRenderer.getWidth(price) / 2f, cy + 64, 1.0f, CARD_W, DARK);
			item(c, handler.currencyStack(), left + textRenderer.getWidth(price) + 1, cy + 59, 0.6f);
			int qty = handler.cardQty(card);
			if (qty > 0) {
				rect(c, cx + CARD_W - 20, cy + 3, 17, 11, BLUE);
				text(c, "x" + qty, cx + CARD_W - 11.5f, cy + 8.5f, 0.9f, 16, WHITE);
			}
			if (in(mx, my, cx, cy, CARD_W, CARD_H)) {
				c.drawBorder(x + cx, y + cy, CARD_W, CARD_H, BLUE);
				hovered = stack;
			}
		}
		if (handler.cardDish(0) < 0 && handler.linked()) text(c, tr("table.no_dishes"), 152, 57, 1.0f, 200, DARK);
		if (handler.pages() > 1) text(c, (handler.page() + 1) + " / " + handler.pages(), 152, 174, 0.8f, 60, SOFT);
		return hovered;
	}

	private String currencyName() {
		ItemStack currency = handler.currencyStack();
		return currency.isEmpty() ? "" : currency.getName().getString();
	}

	/** An empty cart shows this player's orders in progress. */
	private void drawOrders(DrawContext c) {
		text(c, tr("table.basket_empty"), 152, 32, 1.0f, 250, WHITE);
		text(c, tr("kiosk.my_orders"), 152, 52, 1.0f, 250, SOFT);
		boolean any = false;
		for (int i = 0; i < TableOrderScreenHandler.ORDERS; i++) {
			int status = handler.orderStatus(i);
			if (status == 0) continue;
			any = true;
			int top = 62 + i * 36;
			int table = handler.orderTable(i);
			String state = status == TableScreenBlockEntity.READY ? (table == 0 ? "pickup" : "ready")
				: status == TableScreenBlockEntity.COOKING ? "cooking" : "waiting";
			rect(c, 23, top, 257, 32, GREY);
			String where = table == 0 ? tr("pos.pickup") : tr("kitchen.table", table);
			text(c, tr("kiosk.order_n", handler.orderId(i), handler.orderPlates(i)) + " - " + where, 152, top + 10, 1.0f, 250, WHITE);
			text(c, tr("table.status_" + state), 152, top + 23, 1.0f, 250, SOFT);
		}
		if (!any) text(c, tr("table.status_none"), 152, 80, 1.0f, 250, WHITE);
	}

	private void drawHelp(DrawContext c, int mx, int my) {
		rect(c, 23, 21, 257, 148, GREY);
		for (int i = 1; i <= 6; i++) text(c, tr("kiosk.help_" + i), 152, 20 + i * 18, 1.0f, 250, WHITE);
		button(c, 112, 146, 80, 18, true, tr("kiosk.call_staff"), mx, my);
	}

	private void drawDialog(DrawContext c, int mx, int my) {
		MatrixStack m = c.getMatrices();
		m.push();
		m.translate(0, 0, 400); // above the item icons
		c.fill(0, 0, width, height, 0x99000000);
		rect(c, BOX_X - 1, BOX_Y - 1, BOX_W + 2, BOX_H + 2, BLUE);
		rect(c, BOX_X, BOX_Y, BOX_W, BOX_H, BACK);
		boolean add = dialog == DIALOG_ADD;
		float mid = BOX_X + BOX_W / 2f;
		text(c, tr(add ? "table.order_this" : "table.check_out_now"), mid, BOX_Y + 14, 1.5f, BOX_W - 10, WHITE);
		if (add) {
			text(c, dialogStack.getName().getString(), mid, BOX_Y + 48, 1.0f, BOX_W - 10, WHITE);
		} else {
			text(c, tr("table.plates_count", handler.plates()) + " - " + handler.total() + " " + currencyName(),
				mid, BOX_Y + 36, 1.0f, BOX_W - 10, SOFT);
			button(c, BOX_X + 20, BOX_Y + 56, 20, 18, false, "<", mx, my);
			button(c, BOX_X + BOX_W - 40, BOX_Y + 56, 20, 18, false, ">", mx, my);
			String where = handler.table() == 0 ? tr("pos.pickup") : tr("kitchen.table", handler.table());
			text(c, where, mid, BOX_Y + 65, 1.2f, 100, WHITE);
		}
		button(c, BOX_X + 20, BOX_Y + 84, 70, 24, true, tr("table.yes"), mx, my);
		button(c, BOX_X + BOX_W - 90, BOX_Y + 84, 70, 24, false, tr("table.no"), mx, my);
		m.pop();
	}
}
