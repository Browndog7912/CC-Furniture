package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.LockedDoorBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.random.Random;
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
public class LockedSmartDoorBlock extends SmartDoorBlock implements BlockEntityProvider {
//#if MC >= 12004
	public static final MapCodec<LockedSmartDoorBlock> CODEC = createCodec(LockedSmartDoorBlock::new);
//#endif
	private static final int RELOCK_TICKS = 80;
	public static final BooleanProperty LOCKED = BooleanProperty.of("locked");

	public LockedSmartDoorBlock(Settings settings) {
		super(BlockSetType.IRON, settings);
		setDefaultState(getDefaultState().with(LOCKED, true));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends DoorBlock> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(LOCKED);
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return state.get(HALF) == DoubleBlockHalf.LOWER ? new LockedDoorBlockEntity(pos, state) : null;
	}

	/** Whoever places the door owns it: only they can give out keys and cards. */
	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.onPlaced(world, pos, state, placer, stack);
		if (placer instanceof PlayerEntity && world.getBlockEntity(pos) instanceof LockedDoorBlockEntity door) {
			door.owner = placer.getUuid();
			door.markDirty();
		}
	}

	/** Lets a keycard holder through: unlocks and opens, then closes and locks again after a few seconds. */
	public void letIn(World world, BlockPos lower) {
		setLocked(world, lower, false);
		BlockState state = world.getBlockState(lower);
		if (state.isOf(this)) setOpen(null, world, state, lower, true);
		if (world.getBlockEntity(lower) instanceof LockedDoorBlockEntity door) {
			door.relockAt = world.getTime() + RELOCK_TICKS;
			door.markDirty();
			world.scheduleBlockTick(lower, this, RELOCK_TICKS);
		}
	}

	@Override
	public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
		if (!(world.getBlockEntity(pos) instanceof LockedDoorBlockEntity door) || door.relockAt == 0) return;
		long left = door.relockAt - world.getTime();
		// an earlier tick can still be pending when the card is used again
		if (left > 0) world.scheduleBlockTick(pos, this, (int) left);
		else setLocked(world, pos, true);
	}

	/** Never placed open, even next to redstone. */
	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockState state = super.getPlacementState(ctx);
		return state == null ? null : state.with(OPEN, false).with(POWERED, false);
	}

//#if MC >= 12100
	@Override
	protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
	                                        Hand hand, BlockHitResult hit) {
		return Compat.itemResult(onUse(state, world, pos, player, hand, hit));
	}
//#else
	@Override
//#endif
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
		if (world.getBlockEntity(lower) instanceof LockedDoorBlockEntity door && door.relockAt != 0) {
			door.relockAt = 0;       // whoever locks or unlocks it now overrides a keycard's timer
			door.markDirty();
		}
		if (locked && state.get(OPEN)) setOpen(null, world, state, lower, false);
		for (BlockPos p : new BlockPos[] {lower, lower.up()}) {
			BlockState half = world.getBlockState(p);
			if (half.isOf(this)) world.setBlockState(p, half.with(LOCKED, locked), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
		}
		world.playSound(null, lower, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.5f, locked ? 1.6f : 2.0f);
	}
}
