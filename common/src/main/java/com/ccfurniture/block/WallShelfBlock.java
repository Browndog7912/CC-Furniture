package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.WallShelfBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Wall shelf with three display spots. Right-click with an item to put one down, empty hand to take it. */
public class WallShelfBlock extends FacingBlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<WallShelfBlock> CODEC = createCodec(WallShelfBlock::new);
//#endif

	public WallShelfBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new WallShelfBlockEntity(pos, state);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 0, 3, 9, 16, 12.5, 16);
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 0, 6, 9, 16, 7.5, 16);
	}

	/** 0..2 from left to right as seen by someone looking at the shelf. */
	private static int spot(BlockHitResult hit, BlockPos pos, Direction facing) {
		Vec3d l = hit.getPos().subtract(pos.getX(), pos.getY(), pos.getZ());
		double modelX = switch (facing) {
			case EAST -> l.z;
			case SOUTH -> 1.0 - l.x;
			case WEST -> 1.0 - l.z;
			default -> l.x;
		};
		// model x grows to the viewer's left
		return Math.max(0, Math.min(2, (int) ((1.0 - modelX) * 3.0)));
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
		if (!(world.getBlockEntity(pos) instanceof WallShelfBlockEntity shelf)) return ActionResult.PASS;
		int slot = spot(hit, pos, state.get(FACING));
		ItemStack held = player.getStackInHand(hand);
		ItemStack shown = shelf.getStack(slot);

		if (shown.isEmpty()) {
			if (held.isEmpty()) return ActionResult.PASS;
			if (!world.isClient) {
				shelf.setStack(slot, held.copyWithCount(1));
				if (!player.getAbilities().creativeMode) held.decrement(1);
				world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_ADD_ITEM, SoundCategory.BLOCKS, 0.7f, 1.0f);
			}
			return ActionResult.success(world.isClient);
		}
		if (!held.isEmpty()) return ActionResult.PASS;
		if (!world.isClient) {
			player.setStackInHand(hand, shelf.removeStack(slot));
			shelf.markDirty();
			world.playSound(null, pos, SoundEvents.ENTITY_ITEM_FRAME_REMOVE_ITEM, SoundCategory.BLOCKS, 0.7f, 1.0f);
		}
		return ActionResult.success(world.isClient);
	}

	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (!state.isOf(newState.getBlock())) {
			if (world.getBlockEntity(pos) instanceof WallShelfBlockEntity shelf) {
				ItemScatterer.spawn(world, pos, shelf);
				world.updateComparators(pos, this);
			}
			super.onStateReplaced(state, world, pos, newState, moved);
		}
	}

	@Override
	public boolean hasComparatorOutput(BlockState state) { return true; }

	@Override
	public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
		return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(pos));
	}
}
