package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.blockentity.HotelDeskBlockEntity;
import com.ccfurniture.platform.Platform;
import com.ccfurniture.util.Compat;
//#if MC >= 12004
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockWithEntity;
//#endif
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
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

/** Check-in Kiosk: guests rent a room and get their card. */
public class HotelKioskBlock extends FacingBlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<HotelKioskBlock> CODEC = createCodec(HotelKioskBlock::new);
//#endif

	public HotelKioskBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 2.5, 0, 4, 13.5, 14, 12);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new HotelDeskBlockEntity(pos, state);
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
		if (world.getBlockEntity(pos) instanceof HotelDeskBlockEntity desk && player instanceof ServerPlayerEntity sp) {
			if (desk.server() == null) {
				player.sendMessage(Text.translatable("message.cc_furniture.hotel_not_linked"), true);
			} else if (desk.isTerminal() && !desk.server().canUseTerminal(player)) {
				player.sendMessage(Text.translatable("message.cc_furniture.hotel_staff_only"), true);
			} else {
				Platform.openMenu(sp, desk);
			}
		}
		return ActionResult.CONSUME;
	}
}
