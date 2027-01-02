package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import net.minecraft.item.ItemStack;
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.KitchenScreenBlockEntity;
import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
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

/**
 * Wall-mounted kitchen order screen. Right-click: the open orders (anyone). Sneak + right-click links it to the
 * selected restaurant server (see RestaurantEvents).
 */
public class KitchenScreenBlock extends WallMountedBlock {
//#if MC >= 12004
	public static final MapCodec<KitchenScreenBlock> CODEC = createCodec(KitchenScreenBlock::new);
//#endif

	public KitchenScreenBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 1, 2, 12.5, 15, 15, 16);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new KitchenScreenBlockEntity(pos, state);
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
		if (world.getBlockEntity(pos) instanceof KitchenScreenBlockEntity screen && player instanceof ServerPlayerEntity sp) {
			RestaurantServerBlockEntity server = screen.server();
			if (server == null) {
				player.sendMessage(Text.translatable("message.cc_furniture.kitchen_not_linked"), true);
			} else {
				server.openOrders(sp, pos);
			}
		}
		return ActionResult.CONSUME;
	}

	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (!state.isOf(newState.getBlock())) {
			if (!world.isClient && world.getBlockEntity(pos) instanceof KitchenScreenBlockEntity screen
				&& screen.getServerPos() != null && world.isChunkLoaded(screen.getServerPos())
				&& world.getBlockEntity(screen.getServerPos()) instanceof RestaurantServerBlockEntity server) {
				server.unregisterKitchen(pos);
			}
			super.onStateReplaced(state, world, pos, newState, moved);
		}
	}
}
