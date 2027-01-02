package com.ccfurniture.remote;

import com.ccfurniture.util.Compat;
//#if MC >= 12100
import net.minecraft.item.tooltip.TooltipType;
//#else
import net.minecraft.client.item.TooltipContext;
//#endif
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * A remote for a CC: Tweaked computer and for a smart home. Right-click shows its buttons; sneak + right-click, or
 * right-click with it in the off hand, switches keyboard mode (the real keys press the buttons, without a GUI).
 */
public class SmartTvRemoteItem extends Item {
	/** What right-clicking does; set by the client (this class is also loaded on dedicated servers). */
	public static BiConsumer<PlayerEntity, Hand> clientUse = (player, hand) -> {};

	static final String COMPUTER = "Computer";
	static final String COMPUTER_DIM = "ComputerDim";
	static final String HOME = "Home";
	static final String HOME_DIM = "HomeDim";
	static final String HOME_MODE = "HomeMode";
	static final String SELECTED = "Selected";

	public SmartTvRemoteItem() {
		super(new Item.Settings().maxCount(1));
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		if (world.isClient) clientUse.accept(player, hand);
		return TypedActionResult.consume(player.getStackInHand(hand));
	}

	@Override
	public boolean hasGlint(ItemStack stack) {
		NbtCompound nbt = Compat.getNbt(stack);
		return nbt != null && (nbt.contains(COMPUTER) || nbt.contains(HOME));
	}

	@Override
//#if MC >= 12100
	public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
//#else
	public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
//#endif
		NbtCompound nbt = Compat.getNbt(stack);
		if (nbt != null && nbt.contains(COMPUTER)) tooltip.add(paired("computer", nbt.getLong(COMPUTER)));
		if (nbt != null && nbt.contains(HOME)) tooltip.add(paired("home", nbt.getLong(HOME)));
		if (!hasGlint(stack)) tooltip.add(Text.translatable("item.cc_furniture.smart_tv_remote.unpaired").formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("item.cc_furniture.smart_tv_remote.keyboard").formatted(Formatting.DARK_GRAY));
	}

	private static Text paired(String what, long packed) {
		BlockPos p = BlockPos.fromLong(packed);
		return Text.translatable("item.cc_furniture.smart_tv_remote." + what, p.getX(), p.getY(), p.getZ()).formatted(Formatting.AQUA);
	}
}
