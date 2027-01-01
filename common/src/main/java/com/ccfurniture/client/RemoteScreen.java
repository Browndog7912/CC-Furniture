package com.ccfurniture.client;

import com.ccfurniture.remote.RemoteButton;
import com.ccfurniture.remote.RemoteNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** All the remote's buttons, in the bottom right corner. The keyboard works here too. */
public class RemoteScreen extends Screen {
	private static final int W = 132, H = 206, MARGIN = 6;

	private final Hand hand;
	private Text status = Text.empty();

	public RemoteScreen(Hand hand) {
		super(Text.translatable("item.cc_furniture.smart_tv_remote"));
		this.hand = hand;
	}

	public void setStatus(Text text) { status = text; }

	private int left() { return width - W - MARGIN; }

	private int top() { return height - H - MARGIN; }

	@Override
	protected void init() {
		int x = left(), y = top();
		add(RemoteButton.HOME, x + 8, y + 22, 56);
		add(RemoteButton.SETTINGS, x + 68, y + 22, 56);
		add(RemoteButton.UP, x + 46, y + 48, 40);
		add(RemoteButton.LEFT, x + 4, y + 70, 40);
		add(RemoteButton.CLICK, x + 46, y + 70, 40);
		add(RemoteButton.RIGHT, x + 88, y + 70, 40);
		add(RemoteButton.DOWN, x + 46, y + 92, 40);
		add(RemoteButton.BACK, x + 8, y + 118, 56);
		add(RemoteButton.PAUSE, x + 68, y + 118, 56);
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cc_furniture.remote.switch"),
			b -> RemoteClient.send(hand, RemoteNetworking.SWITCH, RemoteNetworking.TAP)).dimensions(x + 8, y + 142, W - 16, 20).build());
		RemoteClient.send(hand, RemoteNetworking.QUERY, RemoteNetworking.TAP);
	}

	private void add(RemoteButton button, int x, int y, int w) {
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cc_furniture.remote." + button.id),
			b -> RemoteClient.send(hand, button.ordinal(), RemoteNetworking.TAP)).dimensions(x, y, w, 20).build());
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		RemoteButton button = switch (keyCode) {
			case GLFW.GLFW_KEY_UP -> RemoteButton.UP;
			case GLFW.GLFW_KEY_DOWN -> RemoteButton.DOWN;
			case GLFW.GLFW_KEY_LEFT -> RemoteButton.LEFT;
			case GLFW.GLFW_KEY_RIGHT -> RemoteButton.RIGHT;
			case GLFW.GLFW_KEY_BACKSPACE -> RemoteButton.BACK;
			case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> RemoteButton.HOME;
			case GLFW.GLFW_KEY_TAB -> RemoteButton.PAUSE;
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> RemoteButton.CLICK;
			default -> null;
		};
		if (button == null) return super.keyPressed(keyCode, scanCode, modifiers);
		RemoteClient.send(hand, button.ordinal(), RemoteNetworking.TAP);
		return true;
	}

	/** "*" however this keyboard layout types it. */
	@Override
	public boolean charTyped(char chr, int modifiers) {
		if (chr != '*') return super.charTyped(chr, modifiers);
		RemoteClient.send(hand, RemoteButton.SETTINGS.ordinal(), RemoteNetworking.TAP);
		return true;
	}

	@Override
	public boolean shouldPause() { return false; }

	/** Only the panel: no super call, so the world behind is neither dimmed nor blurred. */
//#if MC >= 12002
	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
//#else
	@Override
	public void renderBackground(DrawContext context) {
//#endif
		int x = left(), y = top();
		context.fill(x, y, x + W, y + H, 0xFF23262E);
		context.fill(x + 2, y + 2, x + W - 2, y + H - 2, 0xFF343844);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
//#if MC < 12002
		renderBackground(context);
//#endif
		super.render(context, mouseX, mouseY, delta);
		int x = left(), y = top();
		context.drawCenteredTextWithShadow(textRenderer, title, x + W / 2, y + 8, 0xFFFFFF);
		List<OrderedText> lines = textRenderer.wrapLines(status, W - 12);
		for (int i = 0; i < Math.min(3, lines.size()); i++) {
			context.drawCenteredTextWithShadow(textRenderer, lines.get(i), x + W / 2, y + 170 + i * 10, 0x9FE0B0);
		}
	}
}
