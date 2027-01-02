package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.blockentity.HotelDoorBlockEntity;
import com.ccfurniture.blockentity.HotelServerBlockEntity;
import com.ccfurniture.item.RoomCardItem;
import com.ccfurniture.item.WrenchItem;
import com.ccfurniture.screen.RoomNumberScreenHandler;
import com.ccfurniture.util.Compat;
//#if MC >= 12004
import com.mojang.serialization.MapCodec;
//#endif
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

/**
 * A hotel room's door. From the hallway it opens for a card of the current stay, or for the hotel's owner. From inside
 * the room (the side it faces away from whoever placed it) it always opens. It closes by itself; redstone does
 * nothing.
 */
public class HotelDoorBlock extends DoorBlock implements BlockEntityProvider {
//#if MC >= 12004
	public static final MapCodec<HotelDoorBlock> CODEC = createCodec(HotelDoorBlock::new);
//#endif
	private static final int CLOSE_TICKS = 60;

	public HotelDoorBlock(Settings settings) {
//#if MC >= 12004
		super(BlockSetType.IRON, settings);
//#else
		super(settings, BlockSetType.IRON);
//#endif
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends DoorBlock> getCodec() { return CODEC; }
//#endif

	public static BlockPos lower(BlockState state, BlockPos pos) {
		return state.get(HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
	}

	@Nullable
	private static HotelDoorBlockEntity door(BlockView world, BlockState state, BlockPos pos) {
		return world.getBlockEntity(lower(state, pos)) instanceof HotelDoorBlockEntity d ? d : null;
	}

	@Nullable
	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return state.get(HALF) == DoubleBlockHalf.LOWER ? new HotelDoorBlockEntity(pos, state) : null;
	}

	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.onPlaced(world, pos, state, placer, stack);
		if (!world.isClient && placer instanceof PlayerEntity player && world.getBlockEntity(pos) instanceof HotelDoorBlockEntity d) {
			d.setOwner(player.getUuid());
		}
	}

	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockState state = super.getPlacementState(ctx);
		return state == null ? null : state.with(OPEN, false).with(POWERED, false);
	}

	/** A placed door stays when the floor under it is dug out, so that can't be used to get past it. */
	@Override
	public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
		if (state.get(HALF) == DoubleBlockHalf.LOWER && world.getBlockState(pos).isOf(this)) return true;
		return super.canPlaceAt(state, world, pos);
	}

	@Override
	public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {}

	@Override
	public float calcBlockBreakingDelta(BlockState state, PlayerEntity player, BlockView world, BlockPos pos) {
		HotelDoorBlockEntity d = door(world, state, pos);
		if (d != null && !d.canManage(player)) return 0.0f;
		return super.calcBlockBreakingDelta(state, player, world, pos);
	}

	/** Past the door panel, on the room's side. */
	private static boolean inside(PlayerEntity player, BlockState state, BlockPos pos) {
		Direction facing = state.get(FACING);
		double along = (player.getX() - pos.getX() - 0.5) * facing.getOffsetX() + (player.getZ() - pos.getZ() - 0.5) * facing.getOffsetZ();
		return along > -0.3;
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
		HotelDoorBlockEntity d = door(world, state, pos);
		if (d == null) return ActionResult.CONSUME;
		ItemStack held = player.getStackInHand(hand);
		if (held.getItem() instanceof WrenchItem) {
			if (!d.canManage(player)) say(player, "message.cc_furniture.hotel_not_owner");
			else if (player instanceof ServerPlayerEntity sp) RoomNumberScreenHandler.open(sp, d);
			return ActionResult.CONSUME;
		}
		HotelServerBlockEntity hotel = d.server();
		if (hotel != null && held.getItem() instanceof RoomCardItem) {
			int room = RoomCardItem.room(held, world, d.serverPos());
			HotelServerBlockEntity.Booking booking = room == d.room() ? hotel.booking(room) : null;
			if (booking != null && RoomCardItem.isFor(held, booking.stay())) {
				swing(world, state, pos, player);
				return ActionResult.CONSUME;
			}
		}
		if (state.get(OPEN) || inside(player, state, pos) || d.canManage(player)) {
			swing(world, state, pos, player);
		} else {
			world.playSound(null, pos, SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.BLOCKS, 0.7f, 1.0f);
			say(player, held.getItem() instanceof RoomCardItem ? "message.cc_furniture.card_denied" : "message.cc_furniture.door_locked");
		}
		return ActionResult.CONSUME;
	}

	/** Opens (closing by itself later) or closes. */
	private void swing(World world, BlockState state, BlockPos pos, PlayerEntity player) {
		boolean open = !state.get(OPEN);
		setOpen(player, world, state, pos, open);
		if (open) world.scheduleBlockTick(lower(state, pos), this, CLOSE_TICKS);
	}

	@Override
	public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
		if (state.get(OPEN)) setOpen(null, world, state, pos, false);
	}

	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (!state.isOf(newState.getBlock())) {
			if (!world.isClient && world.getBlockEntity(pos) instanceof HotelDoorBlockEntity d && d.server() != null) {
				d.server().removeDoor(pos);
			}
			super.onStateReplaced(state, world, pos, newState, moved);
		}
	}

	private static void say(PlayerEntity player, String key) {
		player.sendMessage(Text.translatable(key), true);
	}
}
