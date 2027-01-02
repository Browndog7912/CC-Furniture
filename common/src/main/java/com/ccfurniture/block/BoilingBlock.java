package com.ccfurniture.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** Cookware that can boil water (kettle, pot). BOILING shows steam. */
public abstract class BoilingBlock extends FacingBlockWithEntity {
	public static final BooleanProperty BOILING = BooleanProperty.of("boiling");

	protected BoilingBlock(Settings settings) {
		super(settings);
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(BOILING);
	}

	/** Height of the top of the cookware in blocks, where the steam starts. */
	protected abstract double steamHeight();

	@Override
	public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
		if (!state.get(BOILING)) return;
		world.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3,
			pos.getY() + steamHeight(), pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3, 0.0, 0.03, 0.0);
	}
}
