package com.ccfurniture.smarthome;

import com.ccfurniture.block.*;
import com.ccfurniture.blockentity.*;
import com.ccfurniture.climate.Climate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** How the smart home reads and switches each supported appliance. */
public final class SmartDevices {
	/** What a call to {@link #control} can answer with: null means it worked, otherwise a message key. */
	public static final String ERR_THERMOSTAT = "message.cc_furniture.home_use_thermostat";
	public static final String ERR_START = "message.cc_furniture.home_cant_start";
	public static final String ERR_READONLY = "message.cc_furniture.home_read_only";
	public static final String ERR_GONE = "message.cc_furniture.home_gone";

	@Nullable
	public static DeviceType typeOf(BlockState state) {
		Block b = state.getBlock();
		if (b instanceof DeskLampBlock) return DeviceType.DESK_LAMP;
		if (b instanceof FloorLampBlock) return DeviceType.FLOOR_LAMP;
		if (b instanceof SmartCeilingLightBlock) return DeviceType.CEILING_LIGHT;
		if (b instanceof SmartWallLightBlock) return DeviceType.WALL_LIGHT;
		if (b instanceof SmartSwitchBlock) return DeviceType.SMART_SWITCH;
		if (b instanceof SmartButtonBlock) return DeviceType.SMART_BUTTON;
		if (b instanceof MotionSensorBlock) return DeviceType.MOTION_SENSOR;
		if (b instanceof SmartDimmerBlock) return DeviceType.SMART_DIMMER;
		if (b instanceof SmartDoorbellBlock) return DeviceType.DOORBELL;          // before the camera: it is one too
		if (b instanceof SmartCameraBlock) return DeviceType.SMART_CAMERA;
		if (b instanceof LockedSmartDoorBlock) return DeviceType.LOCKED_SMART_DOOR;  // before the plain smart door
		if (b instanceof SmartDoorBlock) return DeviceType.SMART_DOOR;
		if (b instanceof SmartComputerBlock) return DeviceType.SMART_COMPUTER;
		if (b instanceof FanBlock) return DeviceType.FAN;
		if (b instanceof CeilingFanBlock) return DeviceType.CEILING_FAN;
		if (b instanceof BlindsBlock) return DeviceType.BLINDS;
		if (b instanceof AirConditionerBlock) return DeviceType.AIR_CONDITIONER;
		if (b instanceof HeaterBlock) return DeviceType.HEATER;
		if (b instanceof ThermostatBlock) return DeviceType.THERMOSTAT;
		if (b instanceof DishwasherBlock) return DeviceType.DISHWASHER;
		if (b instanceof WashingMachineBlock) return DeviceType.WASHING_MACHINE;
		if (b instanceof MicrowaveBlock) return DeviceType.MICROWAVE;
		if (b instanceof CoffeeMakerBlock) return DeviceType.COFFEE_MAKER;
		if (b instanceof ToasterBlock) return DeviceType.TOASTER;
		if (b instanceof BlenderBlock) return DeviceType.BLENDER;
		if (b instanceof WaffleMakerBlock) return DeviceType.WAFFLE_MAKER;
		return null;
	}

	/** The position to store for a clicked device (floor lamps and doors are stored by their lower half). */
	public static BlockPos canonical(World world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		if (state.getBlock() instanceof FloorLampBlock
			&& state.get(FloorLampBlock.HALF) == net.minecraft.block.enums.DoubleBlockHalf.UPPER) {
			return pos.down();
		}
		if (state.getBlock() instanceof SmartDoorBlock
			&& state.get(net.minecraft.block.DoorBlock.HALF) == net.minecraft.block.enums.DoubleBlockHalf.UPPER) {
			return pos.down();
		}
		return pos;
	}

	/** The block shown as the device's icon. */
	public static ItemStack icon(DeviceType type) {
		Block block = switch (type) {
			case DESK_LAMP -> ModBlocks.DESK_LAMP;
			case FLOOR_LAMP -> ModBlocks.FLOOR_LAMP;
			case CEILING_LIGHT -> ModBlocks.SMART_CEILING_LIGHT;
			case WALL_LIGHT -> ModBlocks.SMART_WALL_LIGHT;
			case FAN -> ModBlocks.FAN;
			case CEILING_FAN -> ModBlocks.CEILING_FAN;
			case BLINDS -> ModBlocks.BLINDS;
			case AIR_CONDITIONER -> ModBlocks.AIR_CONDITIONER;
			case HEATER -> ModBlocks.HEATER;
			case THERMOSTAT -> ModBlocks.THERMOSTAT;
			case DISHWASHER -> ModBlocks.DISHWASHER;
			case WASHING_MACHINE -> ModBlocks.WASHING_MACHINE;
			case MICROWAVE -> ModBlocks.MICROWAVE;
			case COFFEE_MAKER -> ModBlocks.COFFEE_MAKER;
			case TOASTER -> ModBlocks.TOASTER;
			case BLENDER -> ModBlocks.BLENDER;
			case WAFFLE_MAKER -> ModBlocks.WAFFLE_MAKER;
			case SMART_SWITCH -> ModBlocks.SMART_SWITCH;
			case SMART_BUTTON -> ModBlocks.SMART_BUTTON;
			case MOTION_SENSOR -> ModBlocks.MOTION_SENSOR;
			case SMART_DIMMER -> ModBlocks.SMART_DIMMER;
			case SMART_CAMERA -> ModBlocks.SMART_CAMERA;
			case SMART_COMPUTER -> ModBlocks.SMART_COMPUTER;
			case SMART_DOOR -> ModBlocks.SMART_DOOR;
			case LOCKED_SMART_DOOR -> ModBlocks.LOCKED_SMART_DOOR;
			case DOORBELL -> ModBlocks.SMART_DOORBELL;
		};
		return new ItemStack(block);
	}

	private static BooleanProperty property(DeviceType type) {
		return switch (type) {
			case DESK_LAMP -> DeskLampBlock.ON;
			case FLOOR_LAMP -> FloorLampBlock.ON;
			case CEILING_LIGHT, WALL_LIGHT -> SmartLightBlock.ON;
			case SMART_SWITCH -> SmartSwitchBlock.ON;
			case SMART_BUTTON -> SmartButtonBlock.POWERED;
			case SMART_CAMERA -> SmartCameraBlock.ON;
			case SMART_DOOR, LOCKED_SMART_DOOR -> net.minecraft.block.DoorBlock.OPEN;
			case DOORBELL -> SmartDoorbellBlock.POWERED;
			case FAN -> FanBlock.ON;
			case BLINDS -> BlindsBlock.OPEN;
			case AIR_CONDITIONER, HEATER -> ClimateUnitBlock.ON;
			case DISHWASHER -> DishwasherBlock.RUNNING;
			case WASHING_MACHINE -> WashingMachineBlock.RUNNING;
			case MICROWAVE -> MicrowaveBlock.RUNNING;
			case COFFEE_MAKER -> CoffeeMakerBlock.RUNNING;
			case TOASTER -> ToasterBlock.RUNNING;
			case BLENDER -> BlenderBlock.RUNNING;
			case WAFFLE_MAKER -> WaffleMakerBlock.RUNNING;
			default -> throw new IllegalArgumentException(type.id);
		};
	}

	/** On / open / running. */
	public static boolean isOn(World world, BlockPos pos, BlockState state, DeviceType type) {
		return switch (type) {
			case CEILING_FAN -> state.get(CeilingFanBlock.SPEED) > 0;
			case THERMOSTAT -> world.getBlockEntity(pos) instanceof ThermostatBlockEntity t && t.getMode() != Climate.Mode.OFF;
			case MOTION_SENSOR -> state.get(MotionSensorBlock.HOLD) > 0;
			case SMART_COMPUTER -> world.getBlockEntity(pos) instanceof SmartComputerBlockEntity c && c.isOn();
			case SMART_DOOR, LOCKED_SMART_DOOR -> DoorGroups.anyOpen(world, pos);
			case SMART_DIMMER -> state.get(SmartDimmerBlock.LEVEL) > 0;
			default -> state.get(property(type));
		};
	}

	/** The room temperature for a thermostat; colour * 10 + brightness for a smart light; 1 for a locked door; otherwise -100. */
	public static int detail(World world, BlockPos pos, DeviceType type) {
		if (type == DeviceType.LOCKED_SMART_DOOR) {
			return DoorGroups.allLocked(world, pos) ? 1 : 0;
		}
		if (type.isSmartLight()) {
			BlockState state = world.getBlockState(pos);
			if (state.getBlock() instanceof SmartLightBlock) {
				return state.get(SmartLightBlock.COLOR).getId() * 10 + state.get(SmartLightBlock.BRIGHTNESS);
			}
		}
		if (type == DeviceType.SMART_DIMMER) return world.getBlockState(pos).get(SmartDimmerBlock.LEVEL);
		if (type == DeviceType.SMART_COMPUTER && world.getBlockEntity(pos) instanceof SmartComputerBlockEntity c) return c.widget().value;
		if (type == DeviceType.THERMOSTAT && world.getBlockEntity(pos) instanceof ThermostatBlockEntity t) {
			return t.getRoomCelsius();
		}
		return -100;
	}

	/** Thermostats: target temperature * 10 + mode (see {@link Climate.Mode}); everything else 0. */
	public static int extra(World world, BlockPos pos, DeviceType type) {
		if (type == DeviceType.THERMOSTAT && world.getBlockEntity(pos) instanceof ThermostatBlockEntity t) {
			return t.getTarget() * 10 + t.getMode().ordinal();
		}
		return 0;
	}

	/**
	 * Switches a device. Machines can only be started ({@code on} = true); asking them to stop does nothing.
	 * @return null if it worked, otherwise a message key
	 */
	@Nullable
	public static String control(World world, BlockPos pos, DeviceType type, boolean on) {
		if (!world.isChunkLoaded(pos)) return ERR_GONE;
		BlockState state = world.getBlockState(pos);
		if (typeOf(state) != type) return ERR_GONE;
		switch (type) {
			case CEILING_FAN -> {
				int speed = on ? CeilingFanBlock.DEFAULT_SPEED : 0;
				if (state.get(CeilingFanBlock.SPEED) != speed) world.setBlockState(pos, state.with(CeilingFanBlock.SPEED, speed), 3);
			}
			case MOTION_SENSOR, DOORBELL -> { return ERR_READONLY; }
			case SMART_DOOR, LOCKED_SMART_DOOR -> {
				// works on a locked door too: that is how somebody is let in
				DoorGroups.setOpen(world, pos, on);
				return null;
			}
			case SMART_COMPUTER -> {
				return world.getBlockEntity(pos) instanceof SmartComputerBlockEntity c && c.setPower(on) ? null : ERR_READONLY;
			}
			case SMART_BUTTON -> {
				if (on) SmartButtonBlock.press(world, pos, state);
				return null;
			}
			case SMART_DIMMER -> {
				int level = on ? (state.get(SmartDimmerBlock.LEVEL) > 0 ? state.get(SmartDimmerBlock.LEVEL) : SmartDimmerBlock.MAX_LEVEL) : 0;
				if (state.get(SmartDimmerBlock.LEVEL) != level) world.setBlockState(pos, state.with(SmartDimmerBlock.LEVEL, level), 3);
				return null;
			}
			case THERMOSTAT -> {
				if (world.getBlockEntity(pos) instanceof ThermostatBlockEntity t) {
					Climate.Mode mode = on ? Climate.Mode.AUTO : Climate.Mode.OFF;
					if (t.getMode() != mode) t.setMode(mode);
				}
			}
			case AIR_CONDITIONER, HEATER -> {
				if (world.getBlockEntity(pos) instanceof ClimateUnitBlockEntity unit && unit.getThermostat() != null) {
					return ERR_THERMOSTAT;
				}
				if (state.get(ClimateUnitBlock.ON) != on) world.setBlockState(pos, state.with(ClimateUnitBlock.ON, on), 3);
			}
			default -> {
				if (type.kind == DeviceType.Kind.MACHINE) {
					if (!on || state.get(property(type))) return null;
					return startMachine(world, pos, type) ? null : ERR_START;
				}
				if (state.get(property(type)) != on) world.setBlockState(pos, state.with(property(type), on), 3);
			}
		}
		world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4f, on ? 1.4f : 1.1f);
		return null;
	}

	/** Smart lights: sets the brightness (1 - 4) or the colour. @return false if it isn't a smart light */
	public static boolean setBrightness(World world, BlockPos pos, int brightness) {
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof SmartLightBlock) || !world.isChunkLoaded(pos)) return false;
		world.setBlockState(pos, state.with(SmartLightBlock.BRIGHTNESS, Math.max(1, Math.min(SmartLightBlock.MAX_BRIGHTNESS, brightness))), 3);
		return true;
	}

	public static boolean setColor(World world, BlockPos pos, net.minecraft.util.DyeColor color) {
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof SmartLightBlock) || !world.isChunkLoaded(pos)) return false;
		world.setBlockState(pos, state.with(SmartLightBlock.COLOR, color), 3);
		return true;
	}

	public static boolean cycleBrightness(World world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof SmartLightBlock)) return false;
		return setBrightness(world, pos, state.get(SmartLightBlock.BRIGHTNESS) % SmartLightBlock.MAX_BRIGHTNESS + 1);
	}

	public static boolean cycleColor(World world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof SmartLightBlock)) return false;
		return setColor(world, pos, net.minecraft.util.DyeColor.byId((state.get(SmartLightBlock.COLOR).getId() + 1) % 16));
	}

	public static boolean setDimmer(World world, BlockPos pos, int level) {
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof SmartDimmerBlock) || !world.isChunkLoaded(pos)) return false;
		world.setBlockState(pos, state.with(SmartDimmerBlock.LEVEL, Math.max(0, Math.min(SmartDimmerBlock.MAX_LEVEL, level))), 3);
		return true;
	}

	public static boolean cycleDimmer(World world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		if (!(state.getBlock() instanceof SmartDimmerBlock)) return false;
		return setDimmer(world, pos, (state.get(SmartDimmerBlock.LEVEL) + 1) % (SmartDimmerBlock.MAX_LEVEL + 1));
	}

	private static boolean startMachine(World world, BlockPos pos, DeviceType type) {
		var be = world.getBlockEntity(pos);
		return switch (type) {
			case DISHWASHER -> be instanceof DishwasherBlockEntity m && m.start();
			case WASHING_MACHINE -> be instanceof WashingMachineBlockEntity m && m.start();
			case MICROWAVE -> be instanceof MicrowaveBlockEntity m && m.start();
			case COFFEE_MAKER -> be instanceof CoffeeMakerBlockEntity m && m.start();
			case TOASTER -> be instanceof ToasterBlockEntity m && m.start();
			case BLENDER -> be instanceof BlenderBlockEntity m && m.start();
			case WAFFLE_MAKER -> be instanceof WaffleMakerBlockEntity m && m.start();
			default -> false;
		};
	}

	private SmartDevices() {}
}
