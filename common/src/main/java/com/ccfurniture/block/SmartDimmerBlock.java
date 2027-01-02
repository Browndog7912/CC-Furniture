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
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * A wall dimmer with levels 0 (off) to 4. Right-click: next level, sneak + right-click: previous. Gives redstone power
 * (0, 4, 8, 11, 15) and sets the brightness of the light it is bound to in the smart home server.
 */
public class SmartDimmerBlock extends SmartWallBlock {
//#if MC >= 12004
	public static final MapCodec<SmartDimmerBlock> CODEC = createCodec(SmartDimmerBlock::new);
//#endif
	public static final int MAX_LEVEL = 4;
	public static final IntProperty LEVEL = IntProperty.of("level", 0, MAX_LEVEL);

	public SmartDimmerBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LEVEL, 0));
	}

//#if MC >= 12004
	@Override
	protected MapCodec<? extends Block> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(LEVEL);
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
		int level = state.get(LEVEL);
		int next = player.isSneaking() ? (level + MAX_LEVEL) % (MAX_LEVEL + 1) : (level + 1) % (MAX_LEVEL + 1);
		world.setBlockState(pos, state.with(LEVEL, next), 3);
		world.playSound(null, pos, SoundEvents.BLOCK_COMPARATOR_CLICK, SoundCategory.BLOCKS, 0.4f, 0.8f + next * 0.12f);
		player.sendMessage(Text.translatable("message.cc_furniture.dimmer_level", next, MAX_LEVEL), true);
		return ActionResult.CONSUME;
	}

	@Override
	public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
		return state.get(LEVEL) * 15 / MAX_LEVEL;
	}
}
