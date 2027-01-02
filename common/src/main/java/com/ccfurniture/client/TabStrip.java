package com.ccfurniture.client;

import java.util.ArrayList;
import java.util.List;

/** Where the HomeView's room tabs go: side by side if they fit, otherwise a scrolling row between two arrows. */
final class TabStrip {
	static final int GAP = 4, ARROW = 10;

	/** item is -1 for "All", otherwise a position in the list of rooms. */
	record Tab(int item, int left, int width) {}

	/** leftArrow and rightArrow are -1 when everything fits. */
	record Layout(List<Tab> tabs, int scroll, int maxScroll, int leftArrow, int rightArrow) {
		boolean scrolls() { return leftArrow >= 0; }
	}

	/** "All" always stays; the rooms scroll. Nothing is placed outside left..right. */
	static Layout layout(int allWidth, int[] widths, int scroll, int left, int right) {
		List<Tab> tabs = new ArrayList<>();
		tabs.add(new Tab(-1, left, allWidth));
		int start = left + allWidth + GAP;
		int total = -GAP;
		for (int w : widths) total += w + GAP;
		int leftArrow = -1, rightArrow = -1, first = 0, maxScroll = 0, end = right;
		if (start + total > right) {
			leftArrow = start;
			rightArrow = right - ARROW;
			start += ARROW + GAP;
			end = rightArrow - GAP;
			// the furthest scroll still fills the row up to the last tab
			maxScroll = widths.length - 1;
			int used = widths[maxScroll];
			while (maxScroll > 0 && used + GAP + widths[maxScroll - 1] <= end - start) used += GAP + widths[--maxScroll];
			first = Math.max(0, Math.min(maxScroll, scroll));
		}
		for (int i = first, x = start; i < widths.length && x + widths[i] <= end; x += widths[i] + GAP, i++) {
			tabs.add(new Tab(i, x, widths[i]));
		}
		return new Layout(tabs, first, maxScroll, leftArrow, rightArrow);
	}

	private TabStrip() {}
}
