package com.ccfurniture.client;

import com.ccfurniture.block.SmartCameraBlock;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MarkerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;

/**
 * A live view through a smart camera. The game's camera is moved to an invisible client-side entity at the lens, so the
 * picture is the real world. The client only has the chunks around the player, so far away cameras have no signal.
 */
public class CameraViewScreen extends Screen {
	/** @param typeKey the translation key of what it is, used when it has no name */
	public record Cam(BlockPos pos, String name, int number, String typeKey) {
		/** A doorbell hangs at head height and looks straight out; a camera hangs high and looks down. */
		float startTilt() { return typeKey.endsWith("doorbell") ? 5 : 20; }
	}

	/** Ticks of black while the view settles. */
	private static final int WARMUP = 6;

	private final List<Cam> cameras;
	private int index;
	/** How far the player has turned the camera from straight ahead. */
	private float pan, tilt;
	private Entity lens;
	private boolean hudWasHidden;
	private boolean active;
	private float health;
	private int warmup = WARMUP;
	/** The message shown instead of a picture, or null while there is one. */
	private String problem;

	public CameraViewScreen(List<Cam> cameras, int index) {
		super(Text.translatable("gui.cc_furniture.camera.title"));
		this.cameras = cameras;
		this.index = Math.floorMod(index, cameras.size());
		this.tilt = cameras.get(this.index).startTilt();
	}

	@Override
	protected void init() {
		if (client == null || client.player == null || client.world == null) return;
		if (!active) {
			active = true;
			hudWasHidden = client.options.hudHidden;
			client.options.hudHidden = true;
			health = client.player.getHealth();
			lens = new MarkerEntity(EntityType.MARKER, client.world);
		}
		if (cameras.size() > 1) {
			addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> change(-1)).dimensions(width / 2 - 82, height - 26, 20, 20).build());
			addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> change(1)).dimensions(width / 2 + 62, height - 26, 20, 20).build());
		}
		addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cc_furniture.home.close"), b -> close())
			.dimensions(width / 2 - 40, height - 26, 80, 20).build());
		aim();
	}

	private void change(int step) {
		index = Math.floorMod(index + step, cameras.size());
		pan = 0;
		tilt = cameras.get(index).startTilt();
		aim();
	}

	/** Puts the game camera on the current smart camera, or back on the player if it has no picture. */
	private void aim() {
		if (client == null || client.player == null || client.world == null || lens == null) return;
		BlockPos pos = cameras.get(index).pos();
		BlockState state = client.world.isChunkLoaded(pos) ? client.world.getBlockState(pos) : null;
		if (state == null || !(state.getBlock() instanceof SmartCameraBlock)) problem = "gui.cc_furniture.camera.no_signal";
		else if (!state.get(SmartCameraBlock.ON)) problem = "gui.cc_furniture.camera.off";
		else problem = null;
		if (problem != null) {
			if (client.getCameraEntity() != client.player) client.setCameraEntity(client.player);
			return;
		}
		Direction facing = state.get(SmartCameraBlock.FACING);
		float yaw = facing.asRotation() + pan;
		double x = pos.getX() + 0.5 + facing.getOffsetX() * 0.1;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5 + facing.getOffsetZ() * 0.1;
		lens.refreshPositionAndAngles(x, y, z, yaw, tilt);
		lens.prevYaw = yaw;
		lens.prevPitch = tilt;
		if (client.getCameraEntity() != lens) client.setCameraEntity(lens);
	}

	private void turn(float byPan, float byTilt) {
		pan = Math.max(-70, Math.min(70, pan + byPan));
		tilt = Math.max(-30, Math.min(75, tilt + byTilt));
		aim();
	}

	@Override
	public void tick() {
		if (client == null || client.player == null || client.world == null || lens == null || lens.getWorld() != client.world) {
			close();
			return;
		}
		// being hurt brings you straight back
		if (client.player.getHealth() < health) {
			close();
			return;
		}
		health = client.player.getHealth();
		if (warmup > 0) warmup--;
		aim();
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		switch (keyCode) {
			case 263 -> turn(-5, 0);       // left
			case 262 -> turn(5, 0);        // right
			case 265 -> turn(0, -5);       // up
			case 264 -> turn(0, 5);        // down
			case 65 -> change(-1);         // A
			case 68 -> change(1);          // D
			default -> { return super.keyPressed(keyCode, scanCode, modifiers); }
		}
		return true;
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		turn((float) dx * 0.4f, (float) dy * 0.4f);
		return true;
	}

	/** Called whenever this screen goes away, however that happens. */
	@Override
	public void removed() {
		if (client != null && active) {
			active = false;
			client.options.hudHidden = hudWasHidden;
			if (client.player != null) client.setCameraEntity(client.player);
		}
	}

	@Override
	public boolean shouldPause() { return false; }

	/** No dimming: the world behind is the picture. */
//#if MC >= 12002
	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {}
//#else
	@Override
	public void renderBackground(DrawContext context) {}
//#endif

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		if (problem != null || warmup > 0) context.fill(0, 0, width, height, 0xFF000000);
		if (problem != null) {
			context.drawCenteredTextWithShadow(textRenderer, Text.translatable(problem), width / 2, height / 2 - 4, 0xFFFFFF);
		} else {
			context.fill(8, 9, 14, 15, System.currentTimeMillis() / 600 % 2 == 0 ? 0xFFFF4040 : 0xFF802020);
			context.drawTextWithShadow(textRenderer, Text.translatable("gui.cc_furniture.camera.live"), 18, 8, 0xFFFFFF);
		}
		Cam cam = cameras.get(index);
		String name = !cam.name().isEmpty() ? cam.name()
			: Text.translatable(cam.typeKey()).getString() + (cam.number() > 0 ? " " + cam.number() : "");
		context.drawCenteredTextWithShadow(textRenderer, name + "  " + (index + 1) + "/" + cameras.size(), width / 2, 8, 0xFFFFFF);
		context.drawCenteredTextWithShadow(textRenderer, Text.translatable("gui.cc_furniture.camera.hint"), width / 2, height - 40, 0xC0C0C0);
		super.render(context, mouseX, mouseY, delta);
	}
}
