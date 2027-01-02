package com.ccfurniture.remote;

import com.ccfurniture.CCFurniture;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Types on CC: Tweaked computers. CC has no public API for this, so it goes through reflection on its own classes
 * (written against CC: Tweaked 1.110.2). Nothing here needs CC to be installed.
 */
final class CcComputers {
	private static final String BASE = "dan200.computercraft.shared.computer.blocks.AbstractComputerBlockEntity";
	private static final String COMMAND = "dan200.computercraft.shared.computer.blocks.CommandComputerBlockEntity";

	static boolean isComputer(@Nullable BlockEntity be) { return extendsClass(be, BASE); }

	static boolean isCommandComputer(@Nullable BlockEntity be) { return extendsClass(be, COMMAND); }

	private static boolean extendsClass(@Nullable Object o, String name) {
		for (Class<?> c = o == null ? null : o.getClass(); c != null; c = c.getSuperclass()) {
			if (c.getName().equals(name)) return true;
		}
		return false;
	}

	/** CC's own check: close enough, and the player has the key if the computer is locked. */
	static boolean isUsable(BlockEntity be, PlayerEntity player) {
		try {
			for (var method : be.getClass().getMethods()) {
				if (method.getName().equals("isUsable") && method.getParameterCount() == 1) {
					return (Boolean) method.invoke(be, player);
				}
			}
		} catch (ReflectiveOperationException e) {
			warn(e);
		}
		return false;
	}

	/** The running computer, or null if it is off. */
	@Nullable
	static Object running(BlockEntity be) {
		try {
			Object computer = be.getClass().getMethod("getServerComputer").invoke(be);
			if (computer == null || !(Boolean) computer.getClass().getMethod("isOn").invoke(computer)) return null;
			return computer;
		} catch (ReflectiveOperationException e) {
			warn(e);
			return null;
		}
	}

	static void queueEvent(Object computer, String event, Object... args) {
		try {
			computer.getClass().getMethod("queueEvent", String.class, Object[].class).invoke(computer, event, args);
		} catch (ReflectiveOperationException e) {
			warn(e);
		}
	}

	private static boolean warned;

	private static void warn(Exception e) {
		if (!warned) CCFurniture.LOGGER.warn("Smart TV Remote can't reach CC: Tweaked computers with this version of it", e);
		warned = true;
	}

	private CcComputers() {}
}
