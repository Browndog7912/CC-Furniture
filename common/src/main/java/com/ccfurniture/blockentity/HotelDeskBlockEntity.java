package com.ccfurniture.blockentity;

import com.ccfurniture.block.HotelTerminalBlock;
import com.ccfurniture.platform.ModMenuFactory;
import com.ccfurniture.screen.HotelDeskScreenHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** A Check-in Kiosk or Check-in POS Terminal. */
public class HotelDeskBlockEntity extends HotelLinkedBlockEntity implements ModMenuFactory {
	public HotelDeskBlockEntity(BlockPos pos, BlockState state) {
		super(ModBlockEntities.HOTEL_DESK, pos, state);
	}

	public boolean isTerminal() { return getCachedState().getBlock() instanceof HotelTerminalBlock; }

	@Override
	public Text getDisplayName() {
		return Text.translatable("container.cc_furniture." + (isTerminal() ? "checkin_terminal" : "checkin_kiosk"));
	}

	@Override
	public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity player) {
		return new HotelDeskScreenHandler(syncId, inventory, this);
	}

	@Override
	public void writeScreenOpeningData(ServerPlayerEntity player, PacketByteBuf buf) { buf.writeBoolean(isTerminal()); }
}
