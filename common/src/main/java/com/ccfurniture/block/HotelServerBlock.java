package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.blockentity.HotelServerBlockEntity;
import com.ccfurniture.util.Compat;
//#if MC >= 12004
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockWithEntity;
//#endif
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** A hotel's server. Right-click (owner): the settings. Link Tool: select it, then link desks and doors. */
public class HotelServerBlock extends FacingBlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<HotelServerBlock> CODEC = createCodec(HotelServerBlock::new);
//#endif

	public HotelServerBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 3, 0, 2.5, 13, 14, 13);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new HotelServerBlockEntity(pos, state);
	}

	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		if (!world.isClient && placer instanceof PlayerEntity player
			&& world.getBlockEntity(pos) instanceof HotelServerBlockEntity server) {
			server.setOwner(player.getUuid());
		}
	}

	@Override
	public float calcBlockBreakingDelta(BlockState state, PlayerEntity player, BlockView world, BlockPos pos) {
		if (world.getBlockEntity(pos) instanceof HotelServerBlockEntity server && !server.canBreak(player)) return 0.0f;
		return super.calcBlockBreakingDelta(state, player, world, pos);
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
		if (world.getBlockEntity(pos) instanceof HotelServerBlockEntity server) {
			if (!server.canManage(player)) player.sendMessage(Text.translatable("message.cc_furniture.hotel_not_owner"), true);
			else if (player instanceof ServerPlayerEntity sp) server.openSettings(sp);
		}
		return ActionResult.CONSUME;
	}

	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (!state.isOf(newState.getBlock())) {
			if (!world.isClient && world.getBlockEntity(pos) instanceof HotelServerBlockEntity server) {
				// uncollected earnings are not lost
				for (ItemStack stack : server.earningsStacks()) {
					world.spawnEntity(new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
				}
			}
			super.onStateReplaced(state, world, pos, newState, moved);
		}
	}
}
