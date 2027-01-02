package com.ccfurniture.util;

/** A block entity that holds water and can be poured into by taps, purifiers and buckets. */
public interface WaterContainer {
	/** Water that can be taken out, in millilitres. */
	int waterMl();

	int capacityMl();

	/** Whether the water that can be taken out is purified (boiled or filtered). */
	boolean purified();

	/** @return how much was accepted (0 if the container refuses this water or has no room). */
	int addWater(int ml, boolean purified);

	/** @return how much was taken. */
	int takeWater(int ml);

	/** How much more water of this kind fits. */
	default int roomMl(boolean purified) { return capacityMl() - waterMl(); }
}
