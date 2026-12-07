package com.ccfurniture.block;

import com.ccfurniture.blockentity.DrinkingFountainBlockEntity;
import com.ccfurniture.item.ModItems;
import com.ccfurniture.item.ReusableWaterBottleItem;
import com.ccfurniture.util.ToughAsNailsCompat;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Drinking fountain. Empty hand drinks (restores Tough As Nails thirst). Fills buckets, glass bottles
 * and reusable water bottles. With TAN installed a glass bottle becomes TAN's purified water bottle.
 */
public class DrinkingFountainBlock extends BlockWithEntity {
	public static final MapCodec<DrinkingFountainBlock> CODEC = createCodec(DrinkingFountainBlock::new);
	public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
	private static final VoxelShape SHAPE = Block.createCuboidShape(3, 0, 3, 13, 15, 13);

	public DrinkingFountainBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return SHAPE;
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	public BlockState rotate(BlockState state, BlockRotation rotation) {
		return state.with(FACING, rotation.rotate(state.get(FACING)));
	}

	@Override
	public BlockState mirror(BlockState state, BlockMirror mirror) {
		return state.rotate(mirror.getRotation(state.get(FACING)));
	}

	@Override
	public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new DrinkingFountainBlockEntity(pos, state);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		ItemStack held = player.getStackInHand(hand);
		boolean usable = held.isEmpty() || held.isOf(Items.BUCKET) || held.isOf(Items.GLASS_BOTTLE)
			|| held.isOf(ModItems.REUSABLE_WATER_BOTTLE);
		if (!usable) return ActionResult.PASS;
		if (world.isClient) return ActionResult.SUCCESS;
		if (!(world.getBlockEntity(pos) instanceof DrinkingFountainBlockEntity fountain)) return ActionResult.PASS;

		if (!fountain.isEnabled()) {
			player.sendMessage(Text.translatable("message.cc_furniture.fountain_off"), true);
			return ActionResult.CONSUME;
		}

		if (held.isEmpty()) {
			ToughAsNailsCompat.Result result = ToughAsNailsCompat.drink(player, 3, 1.5f);
			if (result == ToughAsNailsCompat.Result.NOT_THIRSTY) {
				player.sendMessage(Text.translatable("message.cc_furniture.fountain_not_thirsty"), true);
				return ActionResult.CONSUME;
			}
			if (result == ToughAsNailsCompat.Result.UNAVAILABLE && ToughAsNailsCompat.isLoaded()) {
				player.sendMessage(Text.translatable("message.cc_furniture.fountain_tan_error"), true);
				return ActionResult.CONSUME;
			}
			play(world, pos, SoundEvents.ENTITY_GENERIC_DRINK);
			fountain.addWaterUsed(100);
		} else if (held.isOf(Items.BUCKET)) {
			player.setStackInHand(hand, ItemUsage.exchangeStack(held, player, new ItemStack(Items.WATER_BUCKET)));
			play(world, pos, SoundEvents.ITEM_BUCKET_FILL);
			fountain.addWaterUsed(1000);
		} else if (held.isOf(Items.GLASS_BOTTLE)) {
			player.setStackInHand(hand, ItemUsage.exchangeStack(held, player, filledGlassBottle()));
			play(world, pos, SoundEvents.ITEM_BOTTLE_FILL);
			fountain.addWaterUsed(250);
		} else {
			if (ReusableWaterBottleItem.getDrinks(held) >= ReusableWaterBottleItem.MAX_DRINKS) {
				player.sendMessage(Text.translatable("message.cc_furniture.bottle_full"), true);
				return ActionResult.CONSUME;
			}
			ReusableWaterBottleItem.setDrinks(held, ReusableWaterBottleItem.MAX_DRINKS);
			play(world, pos, SoundEvents.ITEM_BOTTLE_FILL);
			fountain.addWaterUsed(750);
		}

		if (world instanceof ServerWorld server) {
			server.spawnParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5,
				8, 0.1, 0.05, 0.1, 0.0);
		}
		return ActionResult.CONSUME;
	}

	private static void play(World world, BlockPos pos, net.minecraft.sound.SoundEvent sound) {
		world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0f, 1.0f);
	}

	/** TAN's purified water bottle when available, otherwise a vanilla water bottle. */
	private static ItemStack filledGlassBottle() {
		Item purified = Registries.ITEM.getOrEmpty(new Identifier("toughasnails", "purified_water_bottle")).orElse(null);
		return purified != null ? new ItemStack(purified) : PotionUtil.setPotion(new ItemStack(Items.POTION), Potions.WATER);
	}
}
