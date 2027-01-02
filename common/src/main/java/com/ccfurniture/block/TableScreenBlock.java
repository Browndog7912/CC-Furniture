package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import net.minecraft.item.ItemStack;
import com.ccfurniture.util.Compat;
import com.ccfurniture.platform.Platform;
import com.ccfurniture.blockentity.CounterScreenBlockEntity;
import com.ccfurniture.blockentity.RestaurantServerBlockEntity;
import com.ccfurniture.blockentity.TableScreenBlockEntity;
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

/** A small screen on a stand that sits on a table. Right-click: order from the menu. Sneak-click links it. */
public class TableScreenBlock extends FacingBlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<TableScreenBlock> CODEC = createCodec(TableScreenBlock::new);
//#endif

	public TableScreenBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 3, 0, 5, 13, 11.5, 11);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new TableScreenBlockEntity(pos, state);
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
		if (!(world.getBlockEntity(pos) instanceof TableScreenBlockEntity table)) return ActionResult.PASS;
		if (table.server() == null) {
			player.sendMessage(Text.translatable(table instanceof CounterScreenBlockEntity
				? "message.cc_furniture.counter_not_linked" : "message.cc_furniture.table_not_linked"), true);
			return ActionResult.CONSUME;
		}
		if (player instanceof ServerPlayerEntity sp) Platform.openMenu(sp, table);
		return ActionResult.CONSUME;
	}

	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (!state.isOf(newState.getBlock())) {
			if (!world.isClient && world.getBlockEntity(pos) instanceof TableScreenBlockEntity table
				&& table.getServerPos() != null && world.isChunkLoaded(table.getServerPos())
				&& world.getBlockEntity(table.getServerPos()) instanceof RestaurantServerBlockEntity server) {
				server.unregisterTable(pos);
			}
			super.onStateReplaced(state, world, pos, newState, moved);
		}
	}
}
