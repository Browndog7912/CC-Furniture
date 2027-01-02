package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import net.minecraft.item.ItemStack;
import com.ccfurniture.util.Compat;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** A wall switch: right-click flips it, it gives redstone power while on. Link it to a smart home server to use it there. */
public class SmartSwitchBlock extends SmartWallBlock {
//#if MC >= 12004
	public static final MapCodec<SmartSwitchBlock> CODEC = createCodec(SmartSwitchBlock::new);
//#endif
	public static final BooleanProperty ON = BooleanProperty.of("on");

	public SmartSwitchBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(ON, false));
	}

//#if MC >= 12004
	@Override
	protected MapCodec<? extends Block> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(ON);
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
		world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4f, on ? 0.6f : 0.5f);
		return ActionResult.CONSUME;
	}

	@Override
	public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
		return state.get(ON) ? 15 : 0;
	}
}
