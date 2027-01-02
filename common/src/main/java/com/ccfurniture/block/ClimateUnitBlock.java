package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import net.minecraft.item.ItemStack;
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.ClimateUnitBlockEntity;
import com.ccfurniture.blockentity.ModBlockEntities;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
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
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Shared code of the wall-mounted air conditioner and heater. Unlinked, right-click switches it on or off.
 * Linked, only its thermostat does.
 */
public abstract class ClimateUnitBlock extends WallMountedBlock {
	public static final BooleanProperty ON = BooleanProperty.of("on");

	protected ClimateUnitBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(ON, false));
	}

	public abstract boolean isHeater();

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		super.appendProperties(builder);
		builder.add(ON);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new ClimateUnitBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		if (world.isClient) return validateTicker(type, ModBlockEntities.CLIMATE_UNIT, ClimateUnitBlockEntity::clientTick);
		return validateTicker(type, ModBlockEntities.CLIMATE_UNIT, ClimateUnitBlockEntity::serverTick);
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
		if (!(world.getBlockEntity(pos) instanceof ClimateUnitBlockEntity unit)) return ActionResult.PASS;
		if (unit.getThermostat() != null) {
			player.sendMessage(Text.translatable("message.cc_furniture.climate_use_thermostat"), true);
		} else {
			boolean on = !state.get(ON);
			world.setBlockState(pos, state.with(ON, on), 3);
			world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4f, on ? 1.4f : 1.1f);
		}
		return ActionResult.CONSUME;
	}
}
