package com.ccfurniture.client;

import com.ccfurniture.screen.HotelDeskScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** The Check-in Kiosk and the Check-in POS Terminal. */
public class HotelDeskScreen extends HandledScreen<HotelDeskScreenHandler> {
	private final ButtonWidget[] rooms = new ButtonWidget[HotelDeskScreenHandler.ROOMS];
	private ButtonWidget prev, next, fewer, more, book, checkOut, newCard;

	private void centered(DrawContext context, Text text, int top, int color) {
		context.drawText(textRenderer, text, (backgroundWidth - textRenderer.getWidth(text)) / 2, top, color, false);
	}

	public HotelDeskScreen(HotelDeskScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		this.backgroundWidth = 220;
		this.backgroundHeight = 200;
	}

	private ButtonWidget button(Text label, int id, int left, int top, int width, int height) {
		return addDrawableChild(ButtonWidget.builder(label, b -> Clicks.send(handler.syncId, id))
			.dimensions(x + left, y + top, width, height).build());
	}

	@Override
	protected void init() {
		super.init();
		for (int i = 0; i < HotelDeskScreenHandler.ROOMS; i++) {
			rooms[i] = button(Text.empty(), HotelDeskScreenHandler.ROOM + i, 10 + i % 4 * 51, 34 + i / 4 * 22, 47, 18);
		}
		prev = button(Text.literal("<"), HotelDeskScreenHandler.PREV, 10, 102, 20, 14);
		next = button(Text.literal(">"), HotelDeskScreenHandler.NEXT, 190, 102, 20, 14);
		fewer = button(Text.literal("-"), HotelDeskScreenHandler.NIGHTS_DOWN, 130, 138, 20, 16);
		more = button(Text.literal("+"), HotelDeskScreenHandler.NIGHTS_UP, 190, 138, 20, 16);
		book = button(Text.empty(), HotelDeskScreenHandler.BOOK, 10, 174, 200, 20);
		checkOut = button(Text.translatable("gui.cc_furniture.hotel.check_out"), HotelDeskScreenHandler.CHECK_OUT, 10, 174, 98, 20);
		newCard = button(Text.translatable("gui.cc_furniture.hotel.new_card"), HotelDeskScreenHandler.NEW_CARD, 112, 174, 98, 20);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		boolean mine = handler.myRoom() != 0;
		boolean chosenFree = handler.selected() != 0 && !handler.selectedTaken();
		boolean chosenTaken = handler.selected() != 0 && handler.selectedTaken();
		for (int i = 0; i < rooms.length; i++) {
			int room = handler.roomAt(i);
			rooms[i].visible = room != 0;
			String mark = room == handler.selected() ? "> " : "";
			rooms[i].setMessage(Text.literal(mark + room).formatted(handler.takenAt(i) ? Formatting.RED : Formatting.WHITE));
		}
		prev.visible = next.visible = !mine && handler.pages() > 1;
		fewer.visible = more.visible = !mine && chosenFree;
		book.visible = !mine && chosenFree;
		book.setMessage(Text.translatable("gui.cc_furniture.hotel." + (handler.terminal() ? "charge" : "check_in"),
			handler.price() * handler.nights(), handler.currency().getName()));
		checkOut.visible = newCard.visible = chosenTaken;
//#if MC < 12002
		renderBackground(context);
//#endif
		super.render(context, mouseX, mouseY, delta);
		drawMouseoverTooltip(context, mouseX, mouseY);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
		GuiDraw.panel(context, x, y, backgroundWidth, backgroundHeight);
	}

	@Override
	protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
		context.drawText(textRenderer, title, 10, 8, 0x404040, false);
		if (handler.myRoom() != 0) {
			centered(context, Text.translatable("gui.cc_furniture.hotel.your_room", handler.myRoom()), 60, 0x101010);
			centered(context, Text.translatable("gui.cc_furniture.hotel.time_left", handler.minutesLeft()), 76, 0x404040);
			return;
		}
		centered(context, Text.translatable("gui.cc_furniture.hotel." + (handler.roomAt(0) == 0 ? "no_rooms" : "choose")), 21, 0x404040);
		if (handler.pages() > 1) centered(context, Text.literal((handler.page() + 1) + " / " + handler.pages()), 105, 0x404040);
		if (handler.selected() == 0) return;
		centered(context, Text.translatable("gui.cc_furniture.hotel.room", handler.selected()), 124, 0x101010);
		if (handler.selectedTaken()) {
			centered(context, Text.translatable("gui.cc_furniture.hotel.time_left", handler.minutesLeft()), 142, 0x404040);
		} else {
			context.drawText(textRenderer, Text.translatable("gui.cc_furniture.hotel.nights"), 10, 142, 0x404040, false);
			context.drawText(textRenderer, String.valueOf(handler.nights()), 168, 142, 0x101010, false);
			centered(context, Text.translatable("gui.cc_furniture.hotel.per_night", handler.price(), handler.currency().getName()), 160, 0x606060);
		}
	}
}
