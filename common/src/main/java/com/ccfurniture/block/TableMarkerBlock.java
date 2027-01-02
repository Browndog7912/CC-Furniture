package com.ccfurniture.block;

import com.ccfurniture.blockentity.TableScreenBlockEntity;
//#if MC >= 12004
import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockWithEntity;
//#endif
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * A number sign that makes a table without a screen. It is linked like a table screen and gets a table number, which
 * the POS terminal and the self-service tablet can order for.
 */
public class TableMarkerBlock extends TableScreenBlock {
//#if MC >= 12004
	public static final MapCodec<TableMarkerBlock> CODEC = createCodec(TableMarkerBlock::new);
//#endif

	public TableMarkerBlock(Settings settings) {
		super(settings);
	}

//#if MC >= 12004
	@Override
	public MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
//#endif

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return rotated(state.get(FACING), 3, 0, 5, 13, 12, 11);
	}

	/** Right-click only says which table this is; there is no menu. */
	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (world.isClient) return ActionResult.SUCCESS;
		if (world.getBlockEntity(pos) instanceof TableScreenBlockEntity table) {
			player.sendMessage(table.server() == null ? Text.translatable("message.cc_furniture.marker_not_linked")
				: Text.translatable("gui.cc_furniture.kitchen.table", table.getNumber()), true);
		}
		return ActionResult.CONSUME;
	}
}
