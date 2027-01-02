package com.ccfurniture.screen;

import com.ccfurniture.blockentity.BlenderBlockEntity;
import com.ccfurniture.item.ModItems;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** What differs between the machine GUIs: slot positions, what each slot takes, water tank and cycle length. */
public enum MachineKind {
	BLENDER(new int[][]{{26, 35}, {44, 35}, {62, 35}, {80, 35}}, 0, 60),
	COFFEE_MAKER(new int[][]{{20, 35}, {52, 35}, {88, 35}}, 4, 100),
	TOASTER(new int[][]{{44, 35}, {62, 35}}, 0, 100),
	DISHWASHER(grid(), 4, 100),
	WASHING_MACHINE(grid(), 4, 160),
	/** Slots 0-1 wheat (top row), slots 2-3 eggs (bottom row). */
	WAFFLE_MAKER(new int[][]{{62, 26}, {80, 26}, {62, 50}, {80, 50}}, 0, 120);

	/** Coffee maker slot numbers. */
	public static final int COFFEE_WATER = 0;
	public static final int COFFEE_BEANS = 1;
	public static final int COFFEE_CUPS = 2;

	public final int[][] slots;
	public final int maxWater;
	public final int cycleTicks;

	MachineKind(int[][] slots, int maxWater, int cycleTicks) {
		this.slots = slots;
		this.maxWater = maxWater;
		this.cycleTicks = cycleTicks;
	}

	private static int[][] grid() {
		int[][] out = new int[9][];
		for (int i = 0; i < 9; i++) out[i] = new int[]{26 + (i % 3) * 18, 17 + (i / 3) * 18};
		return out;
	}

	public boolean accepts(int slot, ItemStack stack) {
		return switch (this) {
			case BLENDER -> BlenderBlockEntity.isIngredient(stack);
			case TOASTER -> stack.isOf(ModItems.BREAD_SLICE);
			case WAFFLE_MAKER -> slot < 2 ? stack.isOf(Items.WHEAT) : stack.isOf(Items.EGG);
			case COFFEE_MAKER -> slot == COFFEE_WATER ? stack.isOf(Items.WATER_BUCKET)
				: slot == COFFEE_BEANS && stack.isOf(Items.COCOA_BEANS);
			case DISHWASHER, WASHING_MACHINE -> true;
		};
	}

	public int maxCount(int slot) {
		return switch (this) {
			case BLENDER, TOASTER, WAFFLE_MAKER -> 1;
			case COFFEE_MAKER -> slot == COFFEE_WATER ? 1 : slot == COFFEE_BEANS ? 16 : 8;
			case DISHWASHER, WASHING_MACHINE -> 64;
		};
	}
}
