package com.ccfurniture.block;

import com.ccfurniture.blockentity.MenuBoardBlockEntity;
import com.ccfurniture.blockentity.ModBlockEntities;
//#if MC >= 12004
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockWithEntity;
//#endif
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * A wall board showing a restaurant's menu. Boards side by side and above each other (facing the same way) join into
 * one big board; linking any one of them to the restaurant server is enough.
 */
public class MenuBoardBlock extends WallMountedBlock {
//#if MC >= 12004
	public static final MapCodec<MenuBoardBlock> CODEC = createCodec(MenuBoardBlock::new);
//#endif

	public MenuBoardBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 0, 0, 14, 16, 16, 16);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new MenuBoardBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return world.isClient ? null : validateTicker(type, ModBlockEntities.MENU_BOARD, MenuBoardBlockEntity::tick);
	}
}
