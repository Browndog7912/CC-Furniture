package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.ModBlockEntities;
import com.ccfurniture.blockentity.WaterPurifierBlockEntity;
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
 * Water purifier: filters unpurified water (from a tap above it, or poured in by bucket or bottle) and pours the
 * purified water into the water container below it, or fills buckets and bottles by hand.
 * Right-click with an empty hand to see how much it holds.
 */
public class WaterPurifierBlock extends FacingBlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<WaterPurifierBlock> CODEC = createCodec(WaterPurifierBlock::new);
//#endif
	public static final BooleanProperty ACTIVE = BooleanProperty.of("active");
	private static final VoxelShape SHAPE = Block.createCuboidShape(3, 0, 3, 13, 13, 13);

	public WaterPurifierBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(ACTIVE, false));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(ACTIVE);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return SHAPE;
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new WaterPurifierBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient ? null : validateTicker(type, ModBlockEntities.WATER_PURIFIER, WaterPurifierBlockEntity::tick);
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
		if (!(world.getBlockEntity(pos) instanceof WaterPurifierBlockEntity purifier)) return ActionResult.PASS;

		if (held.isEmpty()) {
			player.sendMessage(Text.translatable("message.cc_furniture.purifier_status", purifier.dirtyMl(), purifier.cleanMl()), true);
		} else {
			WaterInteractions.useContainer(world, pos, player, hand, purifier);
		}
		return ActionResult.CONSUME;
	}

	@Override
	public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
		if (state.get(ACTIVE) && random.nextInt(3) == 0) {
			world.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.35 + random.nextDouble() * 0.3,
				pos.getY() + 0.4 + random.nextDouble() * 0.3, pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0.0, 0.0, 0.0);
		}
	}
}
