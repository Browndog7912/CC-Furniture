package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import net.minecraft.item.ItemStack;
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.CeilingFanBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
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
import net.minecraft.world.WorldView;

/**
 * Smart ceiling fan. Hangs under a block. Right-click cycles the speed (off, 1, 2, 3),
 * sneak + empty hand toggles the light, a redstone signal switches the fan on and off.
 * The blades are drawn by CeilingFanRenderer.
 */
public class CeilingFanBlock extends BlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<CeilingFanBlock> CODEC = createCodec(CeilingFanBlock::new);
//#endif
	public static final int MAX_SPEED = 3;
	/** Speed used when a redstone signal or setOn(true) starts a stopped fan. */
	public static final int DEFAULT_SPEED = 2;
	public static final IntProperty SPEED = IntProperty.of("speed", 0, MAX_SPEED);
	public static final BooleanProperty LIT = Properties.LIT;
	public static final BooleanProperty REVERSED = BooleanProperty.of("reversed");
	public static final BooleanProperty POWERED = Properties.POWERED;
	private static final VoxelShape SHAPE = Block.createCuboidShape(4, 7, 4, 12, 16, 12);

	public CeilingFanBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState()
			.with(SPEED, 0).with(LIT, false).with(REVERSED, false).with(POWERED, false));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(SPEED, LIT, REVERSED, POWERED);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return SHAPE;
	}

	@Override
	public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new CeilingFanBlockEntity(pos, state);
	}

	@Override
	public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
		return Block.sideCoversSmallSquare(world, pos.up(), Direction.DOWN);
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		if (!canPlaceAt(getDefaultState(), ctx.getWorld(), ctx.getBlockPos())) return null;
		boolean powered = ctx.getWorld().isReceivingRedstonePower(ctx.getBlockPos());
		return getDefaultState().with(POWERED, powered).with(SPEED, powered ? DEFAULT_SPEED : 0);
	}

	/** Drops off when the ceiling above it is removed. */
	@Override
	public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
	                                            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
		if (direction == Direction.UP && !canPlaceAt(state, world, pos)) return Blocks.AIR.getDefaultState();
		return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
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
		BlockState next = player.isSneaking()
			? state.cycle(LIT)
			: state.with(SPEED, (state.get(SPEED) + 1) % (MAX_SPEED + 1));
		world.setBlockState(pos, next, 3);
		world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4f, 1.0f + 0.15f * next.get(SPEED));
		return ActionResult.CONSUME;
	}

	@Override
	public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
		if (world.isClient) return;
		boolean powered = world.isReceivingRedstonePower(pos);
		if (powered != state.get(POWERED)) {
			int speed = !powered ? 0 : state.get(SPEED) > 0 ? state.get(SPEED) : DEFAULT_SPEED;
			world.setBlockState(pos, state.with(POWERED, powered).with(SPEED, speed), 3);
		}
	}
}
