package com.ccfurniture.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * A smart door with a lock. While locked, hands and redstone can't open it; the smart home still can. It is placed
 * locked. (It counts as an iron door to the game, so mobs don't open it.)
 */
public class LockedSmartDoorBlock extends SmartDoorBlock {
	public static final MapCodec<LockedSmartDoorBlock> CODEC = createCodec(LockedSmartDoorBlock::new);
	public static final BooleanProperty LOCKED = BooleanProperty.of("locked");

	public LockedSmartDoorBlock(Settings settings) {
		super(BlockSetType.IRON, settings);
		setDefaultState(getDefaultState().with(LOCKED, true));
	}

	@Override
	public MapCodec<? extends DoorBlock> getCodec() { return CODEC; }

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(LOCKED);
	}

	/** Never placed open, even next to redstone. */
	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockState state = super.getPlacementState(ctx);
		return state == null ? null : state.with(OPEN, false).with(POWERED, false);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (world.isClient) return ActionResult.SUCCESS;
		if (state.get(LOCKED)) {
			player.sendMessage(Text.translatable("message.cc_furniture.door_locked"), true);
			world.playSound(null, pos, SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.BLOCKS, 0.7f, 1.0f);
		} else {
			setOpen(player, world, state, pos, !state.get(OPEN));
		}
		return ActionResult.CONSUME;
	}

	@Override
	public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
		if (!state.get(LOCKED)) super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
	}

	/** Locks (closing it first) or unlocks. @param lower the lower half's position */
	public void setLocked(World world, BlockPos lower, boolean locked) {
		BlockState state = world.getBlockState(lower);
		if (!state.isOf(this)) return;
		if (locked && state.get(OPEN)) setOpen(null, world, state, lower, false);
		for (BlockPos p : new BlockPos[] {lower, lower.up()}) {
			BlockState half = world.getBlockState(p);
			if (half.isOf(this)) world.setBlockState(p, half.with(LOCKED, locked), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
		}
		world.playSound(null, lower, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.5f, locked ? 1.6f : 2.0f);
	}
}
