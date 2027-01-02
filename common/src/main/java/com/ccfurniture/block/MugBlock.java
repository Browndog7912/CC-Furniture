package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.MugBlockEntity;
import com.ccfurniture.item.ModItems;
import com.ccfurniture.util.WaterInteractions;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Mug. Fill it from a tap above it, with a bottle of water, or pour a Coffee into it. Right-click with an
 * empty hand to drink it, or with a glass bottle to pour the water back out.
 */
public class MugBlock extends FacingBlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<MugBlock> CODEC = createCodec(MugBlock::new);
//#endif

	public enum Content implements StringIdentifiable {
		EMPTY("empty"), WATER("water"), COFFEE("coffee");

		private final String id;

		Content(String id) { this.id = id; }

		@Override
		public String asString() { return id; }
	}

	public static final EnumProperty<Content> CONTENT = EnumProperty.of("content", Content.class);

	public MugBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(CONTENT, Content.EMPTY));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(CONTENT);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 4.5, 0, 4.5, 12.5, 5, 11.5);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new MugBlockEntity(pos, state);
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
		boolean coffeeItem = held.isOf(ModItems.COFFEE);
		if (!held.isEmpty() && !coffeeItem && !WaterInteractions.isWaterItem(held)) return ActionResult.PASS;
		if (world.isClient) return ActionResult.SUCCESS;
		if (!(world.getBlockEntity(pos) instanceof MugBlockEntity mug)) return ActionResult.PASS;

		if (held.isEmpty()) {
			if (mug.hasCoffee()) {
				mug.setCoffee(false);
				Compat.eat(player, world, new ItemStack(ModItems.COFFEE));
			} else if (mug.waterMl() > 0) {
				WaterInteractions.drink(world, pos, player, mug, MugBlockEntity.CAPACITY_ML);
			}
		} else if (coffeeItem) {
			if (mug.setCoffee(true)) {
				if (!player.getAbilities().creativeMode) held.decrement(1);
				world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.BLOCKS, 0.8f, 1.2f);
			}
		} else {
			WaterInteractions.useContainer(world, pos, player, hand, mug);
		}
		return ActionResult.CONSUME;
	}
}
