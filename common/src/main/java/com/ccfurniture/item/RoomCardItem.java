package com.ccfurniture.item;

import com.ccfurniture.util.Compat;
//#if MC >= 12100
import net.minecraft.item.tooltip.TooltipType;
//#else
import net.minecraft.client.item.TooltipContext;
//#endif
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Opens the doors of one hotel room for one stay. */
public class RoomCardItem extends Item {
	public RoomCardItem() {
		super(new Item.Settings().maxCount(1));
	}

	public static ItemStack create(Item item, World world, BlockPos server, int room, UUID stay) {
		ItemStack stack = new ItemStack(item);
		NbtCompound nbt = new NbtCompound();
		nbt.putLong("Server", server.asLong());
		nbt.putString("Dimension", world.getRegistryKey().getValue().toString());
		nbt.putInt("Room", room);
		nbt.putUuid("Stay", stay);
		Compat.setNbt(stack, nbt);
		return stack;
	}

	/** The room on the card if it belongs to this hotel, else 0. The stay may be over. */
	public static int room(ItemStack stack, World world, BlockPos server) {
		NbtCompound nbt = Compat.getNbt(stack);
		if (nbt == null || !nbt.contains("Server") || nbt.getLong("Server") != server.asLong()
			|| !nbt.getString("Dimension").equals(world.getRegistryKey().getValue().toString())) {
			return 0;
		}
		return nbt.getInt("Room");
	}

	/** Whether the card was made for this stay. */
	public static boolean isFor(ItemStack stack, UUID stay) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt != null && nbt.containsUuid("Stay") && nbt.getUuid("Stay").equals(stay);
	}

	@Override
//#if MC >= 12100
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
//#else
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
//#endif
		NbtCompound nbt = Compat.getNbt(stack);
		boolean written = nbt != null && nbt.contains("Room");
		tooltip.add(written ? Text.translatable("item.cc_furniture.room_card.room", nbt.getInt("Room")).formatted(Formatting.AQUA)
			: Text.translatable("item.cc_furniture.room_card.blank").formatted(Formatting.GRAY));
	}
}
