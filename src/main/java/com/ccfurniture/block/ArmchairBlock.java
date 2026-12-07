package com.ccfurniture.block;

import com.ccfurniture.entity.ModEntities;
import com.ccfurniture.entity.SeatEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Armchair: right-click to sit, sneak to get up. */
public class ArmchairBlock extends HorizontalFacingBlock {
	public static final MapCodec<ArmchairBlock> CODEC = createCodec(ArmchairBlock::new);

	public ArmchairBlock(Settings settings) {
		super(settings);
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
	}

	@Override
	public MapCodec<? extends HorizontalFacingBlock> getCodec() { return CODEC; }

	@Override
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getPlacementState(ItemPlacementContext ctx) {
		return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		VoxelShape seat = Block.createCuboidShape(1, 0, 1, 15, 7, 15);
		VoxelShape back = switch (state.get(FACING)) {
			case EAST -> Block.createCuboidShape(1, 7, 1, 4, 16, 15);
			case SOUTH -> Block.createCuboidShape(1, 7, 1, 15, 16, 4);
			case WEST -> Block.createCuboidShape(12, 7, 1, 15, 16, 15);
			default -> Block.createCuboidShape(1, 7, 12, 15, 16, 15);
		};
		return VoxelShapes.union(seat, back);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (player.isSneaking() || player.hasVehicle() || !player.getStackInHand(hand).isEmpty()) return ActionResult.PASS;
		if (world.isClient) return ActionResult.SUCCESS;
		if (!world.getEntitiesByClass(SeatEntity.class, new Box(pos), seat -> true).isEmpty()) return ActionResult.CONSUME;

		SeatEntity seat = new SeatEntity(ModEntities.SEAT, world);
		seat.setPosition(pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() + 0.5);
		world.spawnEntity(seat);
		player.startRiding(seat);
		return ActionResult.CONSUME;
	}
}
