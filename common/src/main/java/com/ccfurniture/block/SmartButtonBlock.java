package com.ccfurniture.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** A wall button: a one second pulse of redstone, and a press for the smart home server it is linked to. */
public class SmartButtonBlock extends SmartWallBlock {
	public static final MapCodec<SmartButtonBlock> CODEC = createCodec(SmartButtonBlock::new);
	public static final BooleanProperty POWERED = BooleanProperty.of("powered");

	public SmartButtonBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(POWERED, false));
	}

	@Override
	protected MapCodec<? extends Block> getCodec() { return CODEC; }

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(POWERED);
	}

	/** Presses the button (from a click or from the smart home server). */
	public static void press(World world, BlockPos pos, BlockState state) {
		if (state.get(POWERED)) return;
		world.setBlockState(pos, state.with(POWERED, true), 3);
		world.scheduleBlockTick(pos, state.getBlock(), 20);
		world.playSound(null, pos, SoundEvents.BLOCK_STONE_BUTTON_CLICK_ON, SoundCategory.BLOCKS, 0.4f, 1.3f);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (world.isClient) return ActionResult.SUCCESS;
		press(world, pos, state);
		return ActionResult.CONSUME;
	}

	@Override
	public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
		if (!state.get(POWERED)) return;
		world.setBlockState(pos, state.with(POWERED, false), 3);
		world.playSound(null, pos, SoundEvents.BLOCK_STONE_BUTTON_CLICK_OFF, SoundCategory.BLOCKS, 0.4f, 1.2f);
	}

	@Override
	public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
		return state.get(POWERED) ? 15 : 0;
	}
}
