package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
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
//#if MC >= 12004
	public static final MapCodec<ToolboxBlock> CODEC = createCodec(ToolboxBlock::new);
//#endif

	public ToolboxBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new ToolboxBlockEntity(pos, state);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 1.5, 0, 4, 14.5, 11, 12);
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
		if (world.getBlockEntity(pos) instanceof ToolboxBlockEntity be) {
			world.playSound(null, pos, SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, SoundCategory.BLOCKS, 0.5f, 1.4f);
			Platform.openMenu(player, be);
		}
		return ActionResult.CONSUME;
	}

	/** Keeps the name given on an anvil. */
	@Override
	public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
//#if MC < 12100
		if (stack.hasCustomName() && world.getBlockEntity(pos) instanceof ToolboxBlockEntity be) {
			be.setCustomName(stack.getName());
		}
//#endif
	}

	/** Survival drops come from the loot table; in creative a filled toolbox is still dropped. */
	@Override
//#if MC >= 12004
	public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
//#else
	public void onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
//#endif
		if (!world.isClient && player.isCreative()
			&& world.getBlockEntity(pos) instanceof ToolboxBlockEntity be && !be.isEmpty()) {
			ItemStack stack = new ItemStack(this);
//#if MC >= 12100
			stack.applyComponentsFrom(be.createComponentMap());
//#else
			be.setStackNbt(stack);
			if (be.hasCustomName()) stack.setCustomName(be.getCustomName());
//#endif
			ItemEntity drop = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
			drop.setToDefaultPickupDelay();
			world.spawnEntity(drop);
		}
//#if MC >= 12004
		return super.onBreak(world, pos, state, player);
//#else
		super.onBreak(world, pos, state, player);
//#endif
	}

	@Override
	public boolean hasComparatorOutput(BlockState state) { return true; }

	@Override
	public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
		return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(pos));
	}
}
