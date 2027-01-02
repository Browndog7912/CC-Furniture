package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.VendingMachineBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import org.jetbrains.annotations.Nullable;

/**
 * Two-block vending machine. Right-click opens the shop, sneak + right-click opens the owner's
 * restock/price GUI. The block entity lives in the lower half.
 */
public class VendingMachineBlock extends FacingBlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<VendingMachineBlock> CODEC = createCodec(VendingMachineBlock::new);
//#endif
	public static final EnumProperty<DoubleBlockHalf> HALF = Properties.DOUBLE_BLOCK_HALF;

	public VendingMachineBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState()
			.with(FACING, Direction.NORTH).with(HALF, DoubleBlockHalf.LOWER));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(HALF);
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return state.get(HALF) == DoubleBlockHalf.LOWER ? new VendingMachineBlockEntity(pos, state) : null;
	}

	/** The block entity of the machine that has a half at this position, or null. */
	@Nullable
	public static VendingMachineBlockEntity machineAt(BlockView world, BlockPos pos, BlockState state) {
		BlockPos base = state.get(HALF) == DoubleBlockHalf.LOWER ? pos : pos.down();
		return world.getBlockEntity(base) instanceof VendingMachineBlockEntity machine ? machine : null;
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 0, 0, 1, 16, 16, 16);
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockPos pos = ctx.getBlockPos();
		World world = ctx.getWorld();
		if (pos.getY() >= world.getTopY() - 1 || !world.getBlockState(pos.up()).canReplace(ctx)) return null;
		return super.getPlacementState(ctx);
	}

	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		world.setBlockState(pos.up(), state.with(HALF, DoubleBlockHalf.UPPER), 3);
		if (!world.isClient && placer instanceof PlayerEntity player
			&& world.getBlockEntity(pos) instanceof VendingMachineBlockEntity machine) {
			machine.setOwner(player.getUuid());
		}
	}

	@Override
	public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
	                                            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		DoubleBlockHalf half = state.get(HALF);
		if (direction == (half == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN)
			&& (!neighborState.isOf(this) || neighborState.get(HALF) == half)) {
			return Blocks.AIR.getDefaultState();
		}
		return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
	}

	/** In creative, breaking the top half must not make the bottom half drop an item. */
	@Override
//#if MC >= 12004
	public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
//#else
	public void onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
//#endif
		if (!world.isClient && player.isCreative() && state.get(HALF) == DoubleBlockHalf.UPPER
			&& world.getBlockState(pos.down()).isOf(this)) {
			world.setBlockState(pos.down(), Blocks.AIR.getDefaultState(), 35);
		}
//#if MC >= 12004
		return super.onBreak(world, pos, state, player);
//#else
		super.onBreak(world, pos, state, player);
//#endif
	}

	/** Other players can't even start cracking the machine. */
	@Override
	public float calcBlockBreakingDelta(BlockState state, PlayerEntity player, BlockView world, BlockPos pos) {
		VendingMachineBlockEntity machine = machineAt(world, pos, state);
		if (machine != null && !machine.canBreak(player)) return 0.0f;
		return super.calcBlockBreakingDelta(state, player, world, pos);
	}

	/** Sneak-clicks are handled by VendingEvents, because vanilla skips onUse when sneaking with an item in hand. */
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
		VendingMachineBlockEntity machine = machineAt(world, pos, state);
		if (machine != null && player instanceof ServerPlayerEntity serverPlayer) machine.openShop(serverPlayer);
		return ActionResult.CONSUME;
	}

	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (!state.isOf(newState.getBlock())) {
			if (world.getBlockEntity(pos) instanceof VendingMachineBlockEntity machine) machine.dropContents();
			super.onStateReplaced(state, world, pos, newState, moved);
		}
	}
}
