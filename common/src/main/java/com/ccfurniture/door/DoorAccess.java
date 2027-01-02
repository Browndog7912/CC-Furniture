package com.ccfurniture.door;

import com.ccfurniture.platform.Platform;
import com.ccfurniture.block.LockedSmartDoorBlock;
import com.ccfurniture.blockentity.LockedDoorBlockEntity;
import com.ccfurniture.item.DoorKeyItem;
import com.ccfurniture.item.KeycardItem;
import com.ccfurniture.item.LinkToolItem;
import com.ccfurniture.smarthome.DoorGroups;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Keys and keycards on locked smart doors.
 * <ul>
 * <li>The owner uses a blank key on the door to cut it; the cut key then locks and unlocks.</li>
 * <li>The owner uses a keycard on the door to let it in; the card then opens the door, which locks itself again.</li>
 * <li>The owner uses the Link Tool on the door to cancel every key and card.</li>
 * </ul>
 * Side by side doors act together, but only those the key or card works on: somebody else's door placed next to
 * yours can't be used to open yours.
 */
public final class DoorAccess {
	public static void register() {
		Platform.onUseBlock((player, world, hand, hit) -> {
			ItemStack stack = player.getStackInHand(hand);
			boolean key = stack.getItem() instanceof DoorKeyItem;
			boolean card = stack.getItem() instanceof KeycardItem;
			if (player.isSpectator() || !key && !card && !(stack.getItem() instanceof LinkToolItem)) return ActionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			BlockState state = world.getBlockState(pos);
			if (!(state.getBlock() instanceof LockedSmartDoorBlock)) return ActionResult.PASS;
			if (!world.isClient) {
				BlockPos lower = state.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.down() : pos;
				if (door(world, lower) != null) {
					if (key) useKey(player, world, lower, stack);
					else if (card) useCard(player, world, lower, stack);
					else reset(player, world, lower);
				}
			}
			return ActionResult.SUCCESS;
		});
	}

	private static LockedDoorBlockEntity door(World world, BlockPos lower) {
		return world.getBlockEntity(lower) instanceof LockedDoorBlockEntity door ? door : null;
	}

	private static boolean locked(World world, BlockPos lower) {
		BlockState state = world.getBlockState(lower);
		return state.getBlock() instanceof LockedSmartDoorBlock && state.get(LockedSmartDoorBlock.LOCKED);
	}

	/** Its owner (or an operator); a door from before doors had owners can be claimed while it is unlocked. */
	private static boolean mayManage(PlayerEntity player, World world, BlockPos lower) {
		LockedDoorBlockEntity door = door(world, lower);
		if (door == null) return false;
		if (player.isCreativeLevelTwoOp()) return true;
		return door.owner == null ? !locked(world, lower) : door.owner.equals(player.getUuid());
	}

	/** The doors of the set that pass the test. */
	private static List<BlockPos> set(World world, BlockPos lower, Predicate<BlockPos> test) {
		List<BlockPos> out = new ArrayList<>();
		for (BlockPos p : DoorGroups.of(world, lower)) if (door(world, p) != null && test.test(p)) out.add(p);
		return out;
	}

	private static void useKey(PlayerEntity player, World world, BlockPos lower, ItemStack stack) {
		UUID cut = DoorKeyItem.lock(stack);
		if (cut == null) {
			if (!mayManage(player, world, lower)) {
				deny(player, world, lower, "message.cc_furniture.key_not_yours");
				return;
			}
			LockedDoorBlockEntity clicked = door(world, lower);
			UUID lock = clicked.lock != null ? clicked.lock : UUID.randomUUID();
			for (BlockPos p : set(world, lower, p -> mayManage(player, world, p))) {
				LockedDoorBlockEntity door = door(world, p);
				if (door.owner == null) door.owner = player.getUuid();
				door.lock = lock;
				door.markDirty();
			}
			DoorKeyItem.cut(stack, lock, lower);
			say(player, "message.cc_furniture.key_cut");
			return;
		}
		if (!cut.equals(door(world, lower).lock)) {
			deny(player, world, lower, "message.cc_furniture.key_wrong");
			return;
		}
		boolean lock = !locked(world, lower);
		for (BlockPos p : set(world, lower, p -> cut.equals(door(world, p).lock))) {
			((LockedSmartDoorBlock) world.getBlockState(p).getBlock()).setLocked(world, p, lock);
		}
		say(player, lock ? "message.cc_furniture.door_now_locked" : "message.cc_furniture.door_now_unlocked");
	}

	private static void useCard(PlayerEntity player, World world, BlockPos lower, ItemStack stack) {
		UUID card = KeycardItem.card(stack);
		if (card != null && door(world, lower).cards.contains(card)) {
			boolean open = locked(world, lower);
			for (BlockPos p : set(world, lower, p -> door(world, p).cards.contains(card))) {
				LockedSmartDoorBlock block = (LockedSmartDoorBlock) world.getBlockState(p).getBlock();
				if (open) block.letIn(world, p);
				else block.setLocked(world, p, true);
			}
			world.playSound(null, lower, SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), SoundCategory.BLOCKS, 0.8f, 1.6f);
			say(player, open ? "message.cc_furniture.card_accepted" : "message.cc_furniture.door_now_locked");
			return;
		}
		if (!mayManage(player, world, lower)) {
			deny(player, world, lower, "message.cc_furniture.card_denied");
			return;
		}
		UUID id = KeycardItem.orNewCard(stack);
		for (BlockPos p : set(world, lower, p -> mayManage(player, world, p))) {
			LockedDoorBlockEntity door = door(world, p);
			if (door.owner == null) door.owner = player.getUuid();
			door.cards.add(id);
			door.markDirty();
		}
		say(player, "message.cc_furniture.card_added");
	}

	private static void reset(PlayerEntity player, World world, BlockPos lower) {
		if (!mayManage(player, world, lower)) {
			deny(player, world, lower, "message.cc_furniture.key_not_yours");
			return;
		}
		for (BlockPos p : set(world, lower, p -> mayManage(player, world, p))) {
			LockedDoorBlockEntity door = door(world, p);
			door.lock = null;
			door.cards.clear();
			door.markDirty();
		}
		say(player, "message.cc_furniture.keys_cleared");
	}

	private static void deny(PlayerEntity player, World world, BlockPos pos, String key) {
		world.playSound(null, pos, SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.BLOCKS, 0.7f, 1.0f);
		say(player, key);
	}

	private static void say(PlayerEntity player, String key) {
		player.sendMessage(Text.translatable(key), true);
	}

	private DoorAccess() {}
}
