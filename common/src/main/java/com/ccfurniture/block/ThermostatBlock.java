package com.ccfurniture.block;

//#if MC >= 12100
import net.minecraft.util.ItemActionResult;
//#endif
import net.minecraft.item.ItemStack;
import com.ccfurniture.util.Compat;
import com.ccfurniture.blockentity.ModBlockEntities;
import com.ccfurniture.blockentity.ThermostatBlockEntity;
import com.ccfurniture.util.ButtonHelper;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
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
 * Wall thermostat. Three buttons under the screen: lower (left), mode (middle), raise (right); clicking anywhere
 * else on it opens the GUI.
 * Sneak + right-click starts linking (see ClimateLinking).
 */
public class ThermostatBlock extends WallMountedBlock {
//#if MC >= 12004
	public static final MapCodec<ThermostatBlock> CODEC = createCodec(ThermostatBlock::new);
//#endif

	public ThermostatBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 3, 3, 13.5, 13, 13, 16);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new ThermostatBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient ? null : validateTicker(type, ModBlockEntities.THERMOSTAT, ThermostatBlockEntity::tick);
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
		if (!(world.getBlockEntity(pos) instanceof ThermostatBlockEntity thermostat)) return ActionResult.PASS;
		Direction facing = state.get(FACING);

		// model x runs right-to-left as the player sees the front, so "lower" has the high x
		boolean lower = ButtonHelper.hit(hit, pos, facing, 10.5, 11.5, 4.5, 5.5);
		boolean mode = ButtonHelper.hit(hit, pos, facing, 7.5, 8.5, 4.5, 5.5);
		boolean raise = ButtonHelper.hit(hit, pos, facing, 4.5, 5.5, 4.5, 5.5);
		if (lower) thermostat.setTarget(thermostat.getTarget() - 1);
		else if (raise) thermostat.setTarget(thermostat.getTarget() + 1);
		else if (mode) thermostat.setMode(thermostat.getMode().next());
		if (!lower && !raise && !mode) {
			thermostat.openGui(player);
			return ActionResult.CONSUME;
		}
		world.playSound(null, pos, SoundEvents.BLOCK_STONE_BUTTON_CLICK_ON, SoundCategory.BLOCKS, 0.5f, 1.6f);
		player.sendMessage(Text.translatable("message.cc_furniture.thermostat_status", thermostat.getRoomCelsius(),
			thermostat.getTarget(), Text.translatable("message.cc_furniture.thermostat_mode_" + thermostat.getMode().id()),
			thermostat.getUnitCount()), true);
		return ActionResult.CONSUME;
	}
}
