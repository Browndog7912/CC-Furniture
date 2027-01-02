package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.platform.Platform;
import com.ccfurniture.blockentity.FridgeBlockEntity;
import com.ccfurniture.blockentity.ModBlockEntities;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A two block tall fridge. The lower half holds the items. Fridges placed before it was tall have TALL = false and
 * keep the old one block look until there is air above them, when they grow.
 */
public class FridgeBlock extends BlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<FridgeBlock> CODEC = createCodec(FridgeBlock::new);
//#endif
	public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
	public static final EnumProperty<DoubleBlockHalf> HALF = Properties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty TALL = BooleanProperty.of("tall");

	public FridgeBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH)
			.with(HALF, DoubleBlockHalf.LOWER).with(TALL, false));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(FACING, HALF, TALL);
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockPos pos = ctx.getBlockPos();
		World world = ctx.getWorld();
		if (pos.getY() >= world.getTopY() - 1 || !world.getBlockState(pos.up()).canReplace(ctx)) return null;
		return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite()).with(TALL, true);
	}

	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		world.setBlockState(pos.up(), state.with(HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_ALL);
	}

	/** Losing one half removes the other. (Breaking the lower half this way drops the fridge.) */
	@Override
	public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
			WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		DoubleBlockHalf half = state.get(HALF);
		Direction other = half == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN;
		if (state.get(TALL) && direction == other && !(neighborState.isOf(this) && neighborState.get(HALF) != half)) {
			return Blocks.AIR.getDefaultState();
		}
		return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
	}

	/** In creative, breaking the top must not drop the fridge from the bottom. */
	@Override
//#if MC >= 12004
	public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
//#else
	public void onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
//#endif
		if (!world.isClient && player.isCreative() && state.get(HALF) == DoubleBlockHalf.UPPER) {
			BlockPos below = pos.down();
			if (world.getBlockState(below).isOf(this)) {
				world.setBlockState(below, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
			}
		}
//#if MC >= 12004
		return super.onBreak(world, pos, state, player);
//#else
		super.onBreak(world, pos, state, player);
//#endif
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient ? null : validateTicker(type, ModBlockEntities.FRIDGE, FridgeBlockEntity::tick);
	}

	@Override
	public BlockState rotate(BlockState state, BlockRotation rotation) {
		return state.with(FACING, rotation.rotate(state.get(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, BlockMirror mirror) {
		return state.rotate(mirror.getRotation(state.get(FACING)));
	}

	@Override
	public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return state.get(HALF) == DoubleBlockHalf.LOWER ? new FridgeBlockEntity(pos, state) : null;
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
		if (state.get(HALF) == DoubleBlockHalf.UPPER) pos = pos.down();
		if (world.getBlockEntity(pos) instanceof FridgeBlockEntity fridge) {
			if (fridge.isLocked()) {
				player.sendMessage(Text.translatable("message.cc_furniture.fridge_locked"), true);
				world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.6f, 1.4f);
				return ActionResult.CONSUME;
			}
			world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 0.6f, 1.2f);
			Platform.openMenu(player, fridge);
		}
		return ActionResult.CONSUME;
	}

	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (!state.isOf(newState.getBlock())) {
			BlockEntity be = world.getBlockEntity(pos);
			if (be instanceof Inventory inv) {
				ItemScatterer.spawn(world, pos, inv);
				world.updateComparators(pos, this);
			}
			super.onStateReplaced(state, world, pos, newState, moved);
		}
	}

	@Override
	public boolean hasComparatorOutput(BlockState state) { return true; }

	@Override
	public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
		BlockPos lower = state.get(HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
		return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(lower));
	}
}
