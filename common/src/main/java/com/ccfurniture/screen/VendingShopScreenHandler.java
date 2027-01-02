package com.ccfurniture.screen;

import com.ccfurniture.blockentity.VendingMachineBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Shop GUI: a 3 x 3 grid of offers. Slots 0-8 show the products and 9-17 the currencies; they are display
 * only. Buying is a button click whose id is the product number.
 */
public class VendingShopScreenHandler extends ScreenHandler {
	private static final int PRODUCTS = VendingMachineBlockEntity.PRODUCTS;
	private static final int DISPLAY_SLOTS = PRODUCTS * 2;
	public static final int CELL_WIDTH = 54;
	public static final int CELL_HEIGHT = 36;

	private final SimpleInventory display = new SimpleInventory(DISPLAY_SLOTS);
	/** 0-8 price amounts, 9-17 stock counts. Sent separately because stock can exceed one stack. */
	private final PropertyDelegate numbers;
	@Nullable
	private final VendingMachineBlockEntity be;

	/** Client side. */
	public VendingShopScreenHandler(int syncId, PlayerInventory playerInventory, PacketByteBuf buf) {
		this(syncId, playerInventory, (VendingMachineBlockEntity) null);
	}

	public VendingShopScreenHandler(int syncId, PlayerInventory playerInventory, @Nullable VendingMachineBlockEntity be) {
		super(ModScreenHandlers.VENDING_SHOP, syncId);
		this.be = be;
		this.numbers = be == null ? new ArrayPropertyDelegate(DISPLAY_SLOTS) : new PropertyDelegate() {
			@Override
			public int get(int i) { return i < PRODUCTS ? be.getAmount(i) : be.getStockCount(i - PRODUCTS); }

			@Override
			public void set(int i, int value) {}

			@Override
			public int size() { return DISPLAY_SLOTS; }
		};

		for (int i = 0; i < PRODUCTS; i++) addSlot(new DisplaySlot(display, i, cellX(i) + 9, cellY(i) + 1));
		for (int i = 0; i < PRODUCTS; i++) addSlot(new DisplaySlot(display, PRODUCTS + i, cellX(i) + 31, cellY(i) + 1));
		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c + r * 9 + 9, 8 + c * 18, 140 + r * 18));
		}
		for (int c = 0; c < 9; c++) addSlot(new Slot(playerInventory, c, 8 + c * 18, 198));
		addProperties(numbers);
		refresh();
	}

	public static int cellX(int i) { return 7 + (i % 3) * CELL_WIDTH; }

	public static int cellY(int i) { return 17 + (i / 3) * CELL_HEIGHT; }

	public int getAmount(int i) { return numbers.get(i); }

	public int getStockCount(int i) { return numbers.get(PRODUCTS + i); }

	private void refresh() {
		if (be == null) return;
		for (int i = 0; i < PRODUCTS; i++) {
			display.setStack(i, be.getProduct(i));
			display.setStack(PRODUCTS + i, be.getCurrency(i).copy());
		}
	}

	@Override
	public void sendContentUpdates() {
		refresh();
		super.sendContentUpdates();
	}

	@Override
	public boolean onButtonClick(PlayerEntity player, int id) {
		if (be == null || !(player instanceof ServerPlayerEntity serverPlayer) || !be.isInReach(player)) return false;
		be.purchase(serverPlayer, id);
		sendContentUpdates();
		return true;
	}

	@Override
	public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
		if (slotIndex >= 0 && slotIndex < DISPLAY_SLOTS) return;
		super.onSlotClick(slotIndex, button, actionType, player);
	}

	@Override
	public boolean canInsertIntoSlot(ItemStack stack, Slot slot) { return !(slot instanceof DisplaySlot); }

	@Override
	public ItemStack quickMove(PlayerEntity player, int slotIndex) { return ItemStack.EMPTY; }

	@Override
	public boolean canUse(PlayerEntity player) { return be == null || be.isInReach(player); }
}
