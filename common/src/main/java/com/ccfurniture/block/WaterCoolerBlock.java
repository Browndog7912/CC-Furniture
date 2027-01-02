package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.WaterCoolerBlockEntity;
import com.ccfurniture.item.ModItems;
import com.ccfurniture.item.ReusableWaterBottleItem;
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
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * Water cooler with a 12 L reservoir. A water purifier on top of it (or a bucket or bottle of purified water)
 * fills it. Empty hand: drink 250 mL (restores Tough As Nails thirst), sneak + empty hand: see how full it is.
 * Fills buckets, glass bottles and reusable bottles.
 */
public class WaterCoolerBlock extends FacingBlockWithEntity {
//#if MC >= 12004
	public static final MapCodec<WaterCoolerBlock> CODEC = createCodec(WaterCoolerBlock::new);
//#endif
	private static final VoxelShape SHAPE = Block.createCuboidShape(3, 0, 3, 13, 15, 13);
	private static final int REUSABLE_BOTTLE_ML = 750;

	public WaterCoolerBlock(Settings settings) {
		super(settings);
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return SHAPE;
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new WaterCoolerBlockEntity(pos, state);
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
		boolean reusable = held.isOf(ModItems.REUSABLE_WATER_BOTTLE);
		if (!held.isEmpty() && !reusable && !WaterInteractions.isWaterItem(held)) return ActionResult.PASS;
		if (world.isClient) return ActionResult.SUCCESS;
		if (!(world.getBlockEntity(pos) instanceof WaterCoolerBlockEntity cooler)) return ActionResult.PASS;

		if (held.isEmpty()) {
			if (player.isSneaking()) {
				player.sendMessage(WaterInteractions.status(cooler), true);
			} else if (WaterInteractions.drink(world, pos, player, cooler, WaterInteractions.BOTTLE_ML)) {
				return ActionResult.CONSUME;
			}
		} else if (reusable) {
			if (ReusableWaterBottleItem.getDrinks(held) >= ReusableWaterBottleItem.MAX_DRINKS) {
				player.sendMessage(Text.translatable("message.cc_furniture.bottle_full"), true);
			} else if (!WaterInteractions.safe(cooler.purified())) {
				player.sendMessage(Text.translatable("message.cc_furniture.water_not_safe"), true);
			} else if (cooler.waterMl() < REUSABLE_BOTTLE_ML) {
				player.sendMessage(Text.translatable("message.cc_furniture.water_not_enough"), true);
			} else {
				cooler.takeWater(REUSABLE_BOTTLE_ML);
				ReusableWaterBottleItem.setDrinks(held, ReusableWaterBottleItem.MAX_DRINKS);
				world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 1.0f, 1.0f);
			}
		} else {
			WaterInteractions.useContainer(world, pos, player, hand, cooler);
		}
		return ActionResult.CONSUME;
	}
}
