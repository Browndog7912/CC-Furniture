package com.ccfurniture.blockentity;

import com.ccfurniture.block.PosTerminalBlock;
import net.minecraft.block.BlockState;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** A self-service ordering tablet or a POS order terminal: linked like a table screen, but with no table number. */
public class CounterScreenBlockEntity extends TableScreenBlockEntity {
	public CounterScreenBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.COUNTER_SCREEN, pos, state);
	}

	public boolean isPos() { return getCachedState().getBlock() instanceof PosTerminalBlock; }

	@Override
	protected boolean listedBy(RestaurantServerBlockEntity s) { return s.hasCounter(pos); }

	@Override
	public Text getDisplayName() {
		return Text.translatable("container.cc_furniture." + (isPos() ? "pos_terminal" : "ordering_tablet"));
	}
}
