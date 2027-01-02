package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import net.minecraft.item.ItemStack;
import com.ccfurniture.util.Compat;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** A camera on a wall. Link it to a smart home server to watch it from a HomeView; right-click turns it off and on. */
public class SmartCameraBlock extends SmartWallBlock {
//#if MC >= 12004
	public static final MapCodec<SmartCameraBlock> CODEC = createCodec(SmartCameraBlock::new);
//#endif
	public static final BooleanProperty ON = BooleanProperty.of("on");

	public SmartCameraBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(ON, true));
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

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 4, 4, 8, 12, 12, 16);
	}

	@Override
	public boolean emitsRedstonePower(BlockState state) { return false; }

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
		player.sendMessage(Text.translatable(on ? "message.cc_furniture.camera_on" : "message.cc_furniture.camera_off"), true);
		return ActionResult.CONSUME;
	}
}
