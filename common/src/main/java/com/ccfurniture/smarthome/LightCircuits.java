package com.ccfurniture.smarthome;

import com.ccfurniture.block.SmartLightBlock;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.NbtCompound;
//#if MC >= 12100
import net.minecraft.registry.RegistryWrapper;
//#endif
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The light circuits of one dimension. The smart lights of a circuit always share on / off, brightness and colour,
 * and a smart home server treats them as one device.
 */
public class LightCircuits extends PersistentState {
	public static final int MAX_LIGHTS = 64;

	/** Circuit id (never reused) to its lights. */
	private final Map<Integer, Set<BlockPos>> circuits = new HashMap<>();
	private final Map<BlockPos, Integer> byPos = new HashMap<>();
	private int nextId = 1;
	private boolean spreading;

	public static LightCircuits get(ServerWorld world) {
		return world.getPersistentStateManager().getOrCreate(
//#if MC >= 12100
			new PersistentState.Type<>(LightCircuits::new, (nbt, registries) -> LightCircuits.fromNbt(nbt, registries), null), "cc_furniture_circuits");
//#elif MC >= 12002
			new PersistentState.Type<>(LightCircuits::new, LightCircuits::fromNbt, null), "cc_furniture_circuits");
//#else
			LightCircuits::fromNbt, LightCircuits::new, "cc_furniture_circuits");
//#endif
	}

	/** The circuit a light is in, or 0. */
	public int idAt(BlockPos pos) { return byPos.getOrDefault(pos, 0); }

	public Set<BlockPos> members(int id) { return Collections.unmodifiableSet(circuits.getOrDefault(id, Set.of())); }

	/** How many lights switch together with this one, itself included. */
	public int size(BlockPos pos) { return idAt(pos) == 0 ? 1 : members(idAt(pos)).size(); }

	/**
	 * Joins the other light (with everything already wired to it) to the anchor's circuit. All of them take on the
	 * anchor's on / off, brightness and colour.
	 * @return false if the circuit would get too big
	 */
	public boolean connect(ServerWorld world, BlockPos anchor, BlockPos other) {
		int id = idAt(anchor), otherId = idAt(other);
		if (id != 0 && id == otherId) return true;
		if (size(anchor) + size(other) > MAX_LIGHTS) return false;
		if (id == 0) {
			id = nextId++;
			add(id, anchor);
		}
		if (otherId == 0) {
			add(id, other);
		} else {
			for (BlockPos p : circuits.remove(otherId)) add(id, p);
		}
		markDirty();
		spread(world, anchor);
		return true;
	}

	private void add(int id, BlockPos pos) {
		circuits.computeIfAbsent(id, k -> new LinkedHashSet<>()).add(pos.toImmutable());
		byPos.put(pos.toImmutable(), id);
	}

	/** Takes a light out of its circuit. @return false if it wasn't in one */
	public boolean remove(BlockPos pos) {
		Integer id = byPos.remove(pos);
		if (id == null) return false;
		Set<BlockPos> lights = circuits.get(id);
		if (lights != null) {
			lights.remove(pos);
			if (lights.isEmpty()) circuits.remove(id);
		}
		markDirty();
		return true;
	}

	/** Copies the on / off, brightness and colour of the light at pos to the rest of its circuit. */
	public void spread(ServerWorld world, BlockPos pos) {
		int id = idAt(pos);
		BlockState source = world.getBlockState(pos);
		// setting the other lights calls back in here
		if (spreading || id == 0 || !(source.getBlock() instanceof SmartLightBlock)) return;
		spreading = true;
		try {
			List<BlockPos> lights = new ArrayList<>(circuits.get(id));
			for (BlockPos p : lights) {
				BlockState state = world.getBlockState(p);
				if (!(state.getBlock() instanceof SmartLightBlock)) {
					remove(p);
					continue;
				}
				BlockState next = state.with(SmartLightBlock.ON, source.get(SmartLightBlock.ON))
					.with(SmartLightBlock.BRIGHTNESS, source.get(SmartLightBlock.BRIGHTNESS))
					.with(SmartLightBlock.COLOR, source.get(SmartLightBlock.COLOR));
				if (next != state) world.setBlockState(p, next, 3);
			}
		} finally {
			spreading = false;
		}
	}

//#if MC >= 12100
	@Override
	public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
//#else
	@Override
	public NbtCompound writeNbt(NbtCompound nbt) {
//#endif
		NbtList list = new NbtList();
		circuits.forEach((id, lights) -> {
			NbtCompound c = new NbtCompound();
			c.putInt("Id", id);
			c.putLongArray("Lights", lights.stream().mapToLong(BlockPos::asLong).toArray());
			list.add(c);
		});
		nbt.put("Circuits", list);
		nbt.putInt("Next", nextId);
		return nbt;
	}

//#if MC >= 12100
	public static LightCircuits fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
//#else
	public static LightCircuits fromNbt(NbtCompound nbt) {
//#endif
		LightCircuits out = new LightCircuits();
		for (NbtElement el : nbt.getList("Circuits", NbtElement.COMPOUND_TYPE)) {
			NbtCompound c = (NbtCompound) el;
			for (long p : c.getLongArray("Lights")) out.add(c.getInt("Id"), BlockPos.fromLong(p));
		}
		out.nextId = Math.max(1, nbt.getInt("Next"));
		return out;
	}
}
