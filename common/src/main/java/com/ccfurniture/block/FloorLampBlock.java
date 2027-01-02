package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.FloorLampBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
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
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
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

/** Two-block floor lamp. Right-click or a redstone signal switches it. Both halves always share ON. */
public class FloorLampBlock extends BlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<FloorLampBlock> CODEC = createCodec(FloorLampBlock::new);
//#endif
	public static final EnumProperty<DoubleBlockHalf> HALF = Properties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty ON = BooleanProperty.of("on");
	public static final BooleanProperty POWERED = Properties.POWERED;
	private static final VoxelShape LOWER = Block.createCuboidShape(4.5, 0, 4.5, 11.5, 16, 11.5);
	private static final VoxelShape UPPER = Block.createCuboidShape(3, 0, 3, 13, 14, 13);

	public FloorLampBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState()
			.with(HALF, DoubleBlockHalf.LOWER).with(ON, false).with(POWERED, false));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(HALF, ON, POWERED);
	}

	@Override
	public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new FloorLampBlockEntity(pos, state);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return state.get(HALF) == DoubleBlockHalf.LOWER ? LOWER : UPPER;
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockPos pos = ctx.getBlockPos();
		World world = ctx.getWorld();
		if (pos.getY() >= world.getTopY() - 1 || !world.getBlockState(pos.up()).canReplace(ctx)) return null;
		boolean powered = world.isReceivingRedstonePower(pos) || world.isReceivingRedstonePower(pos.up());
		return getDefaultState().with(POWERED, powered).with(ON, powered);
	}

	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		world.setBlockState(pos.up(), state.with(HALF, DoubleBlockHalf.UPPER), 3);
	}

	@Override
	public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
	                                            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		DoubleBlockHalf half = state.get(HALF);
		if (direction == (half == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN)) {
			if (!neighborState.isOf(this) || neighborState.get(HALF) == half) return Blocks.AIR.getDefaultState();
			return state.with(ON, neighborState.get(ON)).with(POWERED, neighborState.get(POWERED));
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
		boolean on = !state.get(ON);
		world.setBlockState(pos, state.with(ON, on), 3);
		world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4f, on ? 1.4f : 1.1f);
		return ActionResult.CONSUME;
	}

	@Override
	public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
		if (world.isClient) return;
		BlockPos other = state.get(HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
		boolean powered = world.isReceivingRedstonePower(pos) || world.isReceivingRedstonePower(other);
		if (powered != state.get(POWERED)) {
			world.setBlockState(pos, state.with(POWERED, powered).with(ON, powered), 3);
		}
	}
}
