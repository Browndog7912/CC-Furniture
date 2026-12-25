package com.ccfurniture.smarthome;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Several lights controlled as one. The HomeViews show the group instead of its members. */
public final class LightGroup {
	public static final int MAX_NAME = 16;

	public final int id;
	public String name;
	/** Positions of the member devices (as stored in the server's device list). */
	public final List<BlockPos> members = new ArrayList<>();

	public LightGroup(int id, String name) {
		this.id = id;
		this.name = name;
	}
}
