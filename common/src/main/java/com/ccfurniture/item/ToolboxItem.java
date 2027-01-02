package com.ccfurniture.item;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;

/** A toolbox can't go inside another toolbox or a shulker box. */
public class ToolboxItem extends BlockItem {
	public ToolboxItem(Block block) {
		super(block, new Item.Settings().maxCount(1));
	}

	@Override
	public boolean canBeNested() { return false; }
}
