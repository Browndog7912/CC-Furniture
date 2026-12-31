package com.ccfurniture.block;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.blockentity.ToolboxBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Toolbox: 9 slots that stay inside when you pick it up (like a small shulker box). */
public class ToolboxBlock extends FacingBlockWithEntity {
	public static final MapCodec<ToolboxBlock> CODEC = createCodec(ToolboxBlock::new);

	public ToolboxBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new ToolboxBlockEntity(pos, state);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 1.5, 0, 4, 14.5, 11, 12);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (world.isClient) return ActionResult.SUCCESS;
		if (world.getBlockEntity(pos) instanceof ToolboxBlockEntity be) {
			world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 0.5f, 1.4f);
			Platform.openMenu(player, be);
		}
		return ActionResult.CONSUME;
	}

	/** Keeps the name given on an anvil. */
	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		if (stack.hasCustomName() && world.getBlockEntity(pos) instanceof ToolboxBlockEntity be) {
			be.setCustomName(stack.getName());
		}
	}

	/** Survival drops come from the loot table; in creative a filled toolbox is still dropped. */
	@Override
	public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
		if (!world.isClient && player.isCreative()
			&& world.getBlockEntity(pos) instanceof ToolboxBlockEntity be && !be.isEmpty()) {
			ItemStack stack = new ItemStack(this);
			be.setStackNbt(stack);
			if (be.hasCustomName()) stack.setCustomName(be.getCustomName());
			ItemEntity drop = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
			drop.setToDefaultPickupDelay();
			world.spawnEntity(drop);
		}
		return super.onBreak(world, pos, state, player);
	}

	@Override
	public boolean hasComparatorOutput(BlockState state) { return true; }

	@Override
	public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
		return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(pos));
	}
}
