package com.ccfurniture.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.DoorBlock;

/** A door the smart home can open and close. It also works by hand and with redstone like a wooden door. */
public class SmartDoorBlock extends DoorBlock {
//#if MC >= 12004
	public static final MapCodec<SmartDoorBlock> CODEC = createCodec(SmartDoorBlock::new);
//#endif

	public SmartDoorBlock(Settings settings) {
		this(BlockSetType.OAK, settings);
	}

	protected SmartDoorBlock(BlockSetType type, Settings settings) {
//#if MC >= 12004
		super(type, settings);
//#else
		super(settings, type);
//#endif
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends DoorBlock> getCodec() { return CODEC; }
//#endif
}
