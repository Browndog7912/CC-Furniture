package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import net.minecraft.item.ItemStack;
import com.ccfurniture.util.Compat;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import com.ccfurniture.smarthome.LightCircuits;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * A light with brightness (1 - 4) and a colour. Right-click: on / off. Sneak + right-click: next brightness.
 * Right-click with a dye: that colour (the dye isn't used up). Link it to a smart home server to control it
 * from a HomeView or a computer. The state holds everything, so there is no block entity.
 */
public abstract class SmartLightBlock extends Block {
	public static final int MAX_BRIGHTNESS = 4;
	public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
	public static final BooleanProperty ON = BooleanProperty.of("on");
	public static final IntProperty BRIGHTNESS = IntProperty.of("brightness", 1, MAX_BRIGHTNESS);
	public static final EnumProperty<DyeColor> COLOR = EnumProperty.of("color", DyeColor.class);

	/** Light level: 3, 7, 11 or 15. */
	public static int luminance(BlockState state) {
		return state.get(ON) ? state.get(BRIGHTNESS) * 4 - 1 : 0;
	}

	protected SmartLightBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(ON, false)
			.with(BRIGHTNESS, MAX_BRIGHTNESS).with(COLOR, DyeColor.WHITE));
	}

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(FACING, ON, BRIGHTNESS, COLOR);
	}

	@Nullable
	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		BlockState state = getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
		return state.canPlaceAt(ctx.getWorld(), ctx.getBlockPos()) ? state : null;
	}

	@Override
	public BlockState rotate(BlockState state, BlockRotation rotation) {
		return state.with(FACING, rotation.rotate(state.get(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, BlockMirror mirror) {
		return state.rotate(mirror.getRotation(state.get(FACING)));
	}

	/** Keeps a light circuit together, however the light was changed (by hand, the smart home, commands). */
	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (world instanceof ServerWorld server) {
			if (!newState.isOf(state.getBlock())) LightCircuits.get(server).remove(pos);
			else if (newState != state) LightCircuits.get(server).spread(server, pos);
		}
		super.onStateReplaced(state, world, pos, newState, moved);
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
		if (player.getStackInHand(hand).getItem() instanceof DyeItem dye) {
			world.setBlockState(pos, state.with(COLOR, dye.getColor()), 3);
			player.sendMessage(Text.translatable("message.cc_furniture.light_color",
				Text.translatable("color.minecraft." + dye.getColor().getName())), true);
			return ActionResult.CONSUME;
		}
		if (player.isSneaking()) {
			int next = state.get(BRIGHTNESS) % MAX_BRIGHTNESS + 1;
			world.setBlockState(pos, state.with(BRIGHTNESS, next).with(ON, true), 3);
			player.sendMessage(Text.translatable("message.cc_furniture.light_brightness", next, MAX_BRIGHTNESS), true);
			return ActionResult.CONSUME;
		}
		boolean on = !state.get(ON);
		world.setBlockState(pos, state.with(ON, on), 3);
		world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4f, on ? 1.4f : 1.1f);
		return ActionResult.CONSUME;
	}
}
