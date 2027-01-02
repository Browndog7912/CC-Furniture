package com.ccfurniture.item;

import net.minecraft.item.Item;

/** Used on a hotel door to set its room number (see HotelDoorBlock). */
public class WrenchItem extends Item {
	public WrenchItem() {
		super(new Item.Settings().maxCount(1));
	}
}
