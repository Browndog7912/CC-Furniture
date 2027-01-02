package com.ccfurniture.client;

import net.minecraft.client.gui.DrawContext;

/** Plain rectangles in the vanilla GUI colours, so the restaurant screens don't need a texture. */
final class GuiDraw {
	static void panel(DrawContext c, int x, int y, int w, int h) {
		c.fill(x, y, x + w, y + h, 0xFF000000);
		c.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
		c.fill(x + 1, y + 1, x + w - 2, y + 2, 0xFFFFFFFF);
		c.fill(x + 1, y + 1, x + 2, y + h - 2, 0xFFFFFFFF);
		c.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, 0xFF555555);
		c.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, 0xFF555555);
	}

	/** An 18x18 slot background whose item is drawn at (x + 1, y + 1). */
	static void slot(DrawContext c, int x, int y) {
		c.fill(x, y, x + 18, y + 18, 0xFF373737);
		c.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
		c.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
	}

	static void inventorySlots(DrawContext c, int x, int y, int top) {
		for (int r = 0; r < 3; r++) for (int col = 0; col < 9; col++) slot(c, x + 7 + col * 18, y + top + r * 18);
		for (int col = 0; col < 9; col++) slot(c, x + 7 + col * 18, y + top + 58);
	}

	private GuiDraw() {}
}
