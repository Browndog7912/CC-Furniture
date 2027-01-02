package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.CookingPotBlockEntity;
import com.ccfurniture.blockentity.ModBlockEntities;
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
import net.minecraft.item.Items;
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
import org.jetbrains.annotations.Nullable;

/**
 * Cooking pot (2 L). Fill it with water, put it on a lit stove, add ingredients: 1 red + 1 brown mushroom
 * (Mushroom Stew) or 3 beetroots (Beetroot Soup). After 10 s it holds 2 servings, which you ladle into vanilla
 * bowls by right-clicking with one. Plain boiling also purifies the water.
 */
public class CookingPotBlock extends BoilingBlock {
//#if MC >= 12004
	public static final MapCodec<CookingPotBlock> CODEC = createCodec(CookingPotBlock::new);
//#endif
	public static final BooleanProperty FILLED = BooleanProperty.of("filled");

	public CookingPotBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(BOILING, false).with(FILLED, false));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(FILLED);
	}

	@Override
	protected double steamHeight() { return 0.5; }

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 0.5, 0, 2, 15.5, 7, 14);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new CookingPotBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient ? null : validateTicker(type, ModBlockEntities.COOKING_POT, CookingPotBlockEntity::tick);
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
		boolean relevant = held.isEmpty() || held.isOf(Items.BOWL) || CookingPotBlockEntity.isIngredient(held)
			|| WaterInteractions.isWaterItem(held);
		if (!relevant) return ActionResult.PASS;
		if (world.isClient) return ActionResult.SUCCESS;
		if (!(world.getBlockEntity(pos) instanceof CookingPotBlockEntity pot)) return ActionResult.PASS;

		if (held.isEmpty()) {
			Text status = WaterInteractions.status(pot);
			if (pot.isBoiling()) status = status.copy().append(Text.translatable("message.cc_furniture.water_boiling"));
			if (pot.getServings() > 0) {
				status = status.copy().append(Text.translatable("message.cc_furniture.pot_servings", pot.getServings(),
					pot.dishItem().getName()));
			}
			player.sendMessage(status, true);
		} else if (held.isOf(Items.BOWL)) {
			ItemStack dish = pot.serve();
			if (dish.isEmpty()) {
				player.sendMessage(Text.translatable("message.cc_furniture.pot_nothing"), true);
			} else {
				if (!player.getAbilities().creativeMode) held.decrement(1);
				player.getInventory().offerOrDrop(dish);
				world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 0.8f, 1.2f);
			}
		} else if (CookingPotBlockEntity.isIngredient(held)) {
			if (pot.addIngredient(held)) {
				if (!player.getAbilities().creativeMode) held.decrement(1);
				world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 0.3f, 1.4f);
			} else {
				player.sendMessage(Text.translatable("message.cc_furniture.pot_cant_add"), true);
			}
		} else {
			WaterInteractions.useContainer(world, pos, player, hand, pot);
		}
		return ActionResult.CONSUME;
	}

	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
		if (!state.isOf(newState.getBlock())) {
			if (world.getBlockEntity(pos) instanceof CookingPotBlockEntity pot) pot.dropIngredients(world, pos);
			super.onStateReplaced(state, world, pos, newState, moved);
		}
	}
}
