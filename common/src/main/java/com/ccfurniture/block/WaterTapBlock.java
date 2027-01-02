package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.ModBlockEntities;
import com.ccfurniture.blockentity.WaterTapBlockEntity;
import com.ccfurniture.util.WaterInteractions;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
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
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Wall tap. Right-click with an empty hand to turn it on or off. While on it pours unpurified water into the
 * water container directly below it (kettle, pot, mug, purifier...). With the tap on, an empty bucket or glass
 * bottle can be filled from it.
 */
public class WaterTapBlock extends WallMountedBlock {
//#if MC >= 12004
	public static final MapCodec<WaterTapBlock> CODEC = createCodec(WaterTapBlock::new);
//#endif
	public static final BooleanProperty ON = BooleanProperty.of("on");

	public WaterTapBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(ON, false));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(ON);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 5, 4, 6, 11, 12, 16);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new WaterTapBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient ? null : validateTicker(type, ModBlockEntities.WATER_TAP, WaterTapBlockEntity::tick);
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
		ItemStack held = player.getStackInHand(hand);
		if (!held.isEmpty() && !WaterInteractions.isWaterItem(held)) return ActionResult.PASS;
		if (world.isClient) return ActionResult.SUCCESS;

		if (held.isEmpty()) {
			boolean on = !state.get(ON);
			world.setBlockState(pos, state.with(ON, on), 3);
			world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.5f, on ? 0.7f : 0.5f);
			player.sendMessage(Text.translatable(on ? "message.cc_furniture.tap_on" : "message.cc_furniture.tap_off"), true);
			return ActionResult.CONSUME;
		}
		if (!state.get(ON)) {
			player.sendMessage(Text.translatable("message.cc_furniture.tap_needed"), true);
			return ActionResult.CONSUME;
		}
		WaterInteractions.fillHeldFromTap(world, pos, player, hand);
		return ActionResult.CONSUME;
	}

	@Override
	public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
		if (!state.get(ON)) return;
		// the spout is in the middle of the block, over the container below
		double x = pos.getX() + 0.5;
		double z = pos.getZ() + 0.5;
		world.addParticle(ParticleTypes.FALLING_WATER, x + (random.nextDouble() - 0.5) * 0.05, pos.getY() + 0.3,
			z + (random.nextDouble() - 0.5) * 0.05, 0.0, 0.0, 0.0);
		if (random.nextInt(3) == 0) {
			world.addParticle(ParticleTypes.SPLASH, x, pos.getY() + 0.02, z, 0.0, 0.0, 0.0);
		}
	}
}
