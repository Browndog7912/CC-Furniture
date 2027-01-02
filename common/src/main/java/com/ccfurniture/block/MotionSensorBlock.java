package com.ccfurniture.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Sees living things moving in front of it (about 6 blocks) and stays active for 5 seconds after the last one.
 * Gives redstone power while active. HOLD counts the half seconds that are left.
 */
public class MotionSensorBlock extends SmartWallBlock {
//#if MC >= 12004
	public static final MapCodec<MotionSensorBlock> CODEC = createCodec(MotionSensorBlock::new);
//#endif
	public static final int MAX_HOLD = 10;
	public static final IntProperty HOLD = IntProperty.of("hold", 0, MAX_HOLD);
	private static final int INTERVAL = 10;

	public MotionSensorBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(HOLD, 0));
	}

//#if MC >= 12004
	@Override
	protected MapCodec<? extends Block> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(HOLD);
	}

	@Override
	public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
		if (!world.isClient && !oldState.isOf(this)) world.scheduleBlockTick(pos, this, INTERVAL);
	}

	private static boolean sees(ServerWorld world, BlockPos pos, Direction facing) {
		int dx = facing.getOffsetX(), dz = facing.getOffsetZ();
		Box box = new Box(pos).offset(dx * 3.0, 0, dz * 3.0)
			.expand(Math.abs(dz) * 3.0 + Math.abs(dx) * 3.0, 1.5, Math.abs(dx) * 3.0 + Math.abs(dz) * 3.0);
		return !world.getEntitiesByClass(LivingEntity.class, box,
			e -> e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStandEntity)).isEmpty();
	}

	@Override
	public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
		int hold = state.get(HOLD);
		int next = sees(world, pos, state.get(FACING)) ? MAX_HOLD : Math.max(0, hold - 1);
		if (next != hold) world.setBlockState(pos, state.with(HOLD, next), 3);
		world.scheduleBlockTick(pos, this, INTERVAL);
	}

	@Override
	public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
		return state.get(HOLD) > 0 ? 15 : 0;
	}
}
