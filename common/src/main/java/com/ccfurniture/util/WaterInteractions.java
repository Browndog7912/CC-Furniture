package com.ccfurniture.util;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.potion.PotionUtil;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Pouring water in and out of {@link WaterContainer}s with buckets and bottles, and drinking from them.
 * Without Tough As Nails all water counts as safe. With it, only purified water is safe (it is what TAN's
 * purified water bottle is), and plain water bottles are the unpurified kind.
 */
public final class WaterInteractions {
	public static final int BOTTLE_ML = 250;
	public static final int BUCKET_ML = 1000;

	private enum Held { NONE, WATER_BUCKET, EMPTY_BUCKET, WATER_BOTTLE, PURIFIED_BOTTLE, EMPTY_BOTTLE }

	/** Whether this water is safe to drink. */
	public static boolean safe(boolean purified) {
		return purified || !ToughAsNailsCompat.isLoaded();
	}

	private static Item purifiedBottleItem() {
		return Registries.ITEM.getOrEmpty(new Identifier("toughasnails", "purified_water_bottle")).orElse(null);
	}

	/** A bottle of water: TAN's purified bottle when that is the right kind and TAN is installed. */
	public static ItemStack waterBottle(boolean purified) {
		Item tan = purifiedBottleItem();
		if (purified && tan != null) return new ItemStack(tan);
		return PotionUtil.setPotion(new ItemStack(Items.POTION), Potions.WATER);
	}

	private static Held classify(ItemStack stack) {
		if (stack.isEmpty()) return Held.NONE;
		if (stack.isOf(Items.WATER_BUCKET)) return Held.WATER_BUCKET;
		if (stack.isOf(Items.BUCKET)) return Held.EMPTY_BUCKET;
		if (stack.isOf(Items.GLASS_BOTTLE)) return Held.EMPTY_BOTTLE;
		Item tan = purifiedBottleItem();
		if (tan != null && stack.isOf(tan)) return Held.PURIFIED_BOTTLE;
		if (stack.isOf(Items.POTION) && PotionUtil.getPotion(stack) == Potions.WATER) return Held.WATER_BOTTLE;
		return Held.NONE;
	}

	/** True for a bucket, a glass bottle or a bottle of water. */
	public static boolean isWaterItem(ItemStack stack) {
		return classify(stack) != Held.NONE;
	}

	/**
	 * Fills the held bucket or bottle from an endless tap (the water is not purified).
	 * @return true if the held item was one it can fill
	 */
	public static boolean fillHeldFromTap(World world, BlockPos pos, PlayerEntity player, Hand hand) {
		ItemStack held = player.getStackInHand(hand);
		Held kind = classify(held);
		if (kind == Held.EMPTY_BUCKET) {
			swap(player, hand, held, new ItemStack(Items.WATER_BUCKET));
			play(world, pos, SoundEvents.ITEM_BUCKET_FILL);
			return true;
		}
		if (kind == Held.EMPTY_BOTTLE) {
			swap(player, hand, held, waterBottle(false));
			play(world, pos, SoundEvents.ITEM_BOTTLE_FILL);
			return true;
		}
		return false;
	}

	/**
	 * Pours the held bucket or bottle into the container, or fills an empty one from it.
	 * @return true if the held item was a bucket or bottle (even if nothing could happen; the player is told why)
	 */
	public static boolean useContainer(World world, BlockPos pos, PlayerEntity player, Hand hand, WaterContainer tank) {
		ItemStack held = player.getStackInHand(hand);
		Held kind = classify(held);
		switch (kind) {
			case WATER_BUCKET -> pourIn(world, pos, player, hand, tank, BUCKET_ML, false, new ItemStack(Items.BUCKET),
				SoundEvents.ITEM_BUCKET_EMPTY);
			case WATER_BOTTLE -> pourIn(world, pos, player, hand, tank, BOTTLE_ML, false, new ItemStack(Items.GLASS_BOTTLE),
				SoundEvents.ITEM_BOTTLE_EMPTY);
			case PURIFIED_BOTTLE -> pourIn(world, pos, player, hand, tank, BOTTLE_ML, true, new ItemStack(Items.GLASS_BOTTLE),
				SoundEvents.ITEM_BOTTLE_EMPTY);
			case EMPTY_BUCKET -> takeOut(world, pos, player, hand, tank, BUCKET_ML, new ItemStack(Items.WATER_BUCKET),
				SoundEvents.ITEM_BUCKET_FILL);
			case EMPTY_BOTTLE -> takeOut(world, pos, player, hand, tank, BOTTLE_ML, waterBottle(tank.purified()),
				SoundEvents.ITEM_BOTTLE_FILL);
			default -> { return false; }
		}
		return true;
	}

	private static void pourIn(World world, BlockPos pos, PlayerEntity player, Hand hand, WaterContainer tank, int ml,
	                           boolean purified, ItemStack leftover, SoundEvent sound) {
		if (tank.roomMl(purified) < ml) {
			player.sendMessage(Text.translatable("message.cc_furniture.water_full"), true);
			return;
		}
		if (tank.addWater(ml, purified) <= 0) {
			player.sendMessage(Text.translatable("message.cc_furniture.water_needs_purified"), true);
			return;
		}
		swap(player, hand, player.getStackInHand(hand), leftover);
		play(world, pos, sound);
	}

	private static void takeOut(World world, BlockPos pos, PlayerEntity player, Hand hand, WaterContainer tank, int ml,
	                            ItemStack filled, SoundEvent sound) {
		if (tank.waterMl() < ml) {
			player.sendMessage(Text.translatable("message.cc_furniture.water_not_enough"), true);
			return;
		}
		tank.takeWater(ml);
		swap(player, hand, player.getStackInHand(hand), filled);
		play(world, pos, sound);
	}

	/** Drinks from a container: restores Tough As Nails thirst when installed. */
	public static boolean drink(World world, BlockPos pos, PlayerEntity player, WaterContainer tank, int ml) {
		if (tank.waterMl() < ml) {
			player.sendMessage(Text.translatable("message.cc_furniture.water_not_enough"), true);
			return false;
		}
		if (!safe(tank.purified())) {
			player.sendMessage(Text.translatable("message.cc_furniture.water_not_safe"), true);
			return false;
		}
		ToughAsNailsCompat.Result result = ToughAsNailsCompat.drink(player, 3, 1.5f);
		if (result == ToughAsNailsCompat.Result.NOT_THIRSTY) {
			player.sendMessage(Text.translatable("message.cc_furniture.fountain_not_thirsty"), true);
			return false;
		}
		if (result == ToughAsNailsCompat.Result.UNAVAILABLE && ToughAsNailsCompat.isLoaded()) {
			player.sendMessage(Text.translatable("message.cc_furniture.fountain_tan_error"), true);
			return false;
		}
		tank.takeWater(ml);
		play(world, pos, SoundEvents.ENTITY_GENERIC_DRINK);
		return true;
	}

	/** "1000 / 2000 mL (purified)" for the action bar. */
	public static Text status(WaterContainer tank) {
		return Text.translatable("message.cc_furniture.water_status", tank.waterMl(), tank.capacityMl(),
			Text.translatable(safe(tank.purified()) ? "message.cc_furniture.water_purified" : "message.cc_furniture.water_dirty"));
	}

	private static void swap(PlayerEntity player, Hand hand, ItemStack held, ItemStack result) {
		player.setStackInHand(hand, ItemUsage.exchangeStack(held, player, result));
	}

	private static void play(World world, BlockPos pos, SoundEvent sound) {
		world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0f, 1.0f);
	}

	private WaterInteractions() {}
}
