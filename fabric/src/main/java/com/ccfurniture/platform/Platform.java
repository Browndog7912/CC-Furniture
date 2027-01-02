package com.ccfurniture.platform;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemGroup;
import net.minecraft.network.PacketByteBuf;
//#if MC >= 12100
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.PacketCodecs;
//#endif
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.nio.file.Path;
import java.util.function.Consumer;

/** Fabric side of everything the shared code needs from a mod loader. */
public final class Platform {
	public static boolean isModLoaded(String id) {
		return FabricLoader.getInstance().isModLoaded(id);
	}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	public static ItemGroup.Builder itemGroup() {
		return FabricItemGroup.builder();
	}

	public static <T extends BlockEntity> BlockEntityType<T> blockEntity(BlockEntityMaker<T> maker, Block... blocks) {
		return FabricBlockEntityTypeBuilder.<T>create(maker::create, blocks).build();
	}

//#if MC >= 12100
	public static <T extends ScreenHandler> ScreenHandlerType<T> menu(BufMenuFactory<T> factory) {
		return new ExtendedScreenHandlerType<T, byte[]>((syncId, inventory, data) ->
			factory.create(syncId, inventory, new PacketByteBuf(Unpooled.wrappedBuffer(data))), PacketCodecs.BYTE_ARRAY);
	}

	public static void openMenu(PlayerEntity player, NamedScreenHandlerFactory factory) {
		if (!(factory instanceof ModMenuFactory menu)) {
			player.openHandledScreen(factory);
			return;
		}
		player.openHandledScreen(new ExtendedScreenHandlerFactory<byte[]>() {
			@Override
			public Text getDisplayName() {
				return menu.getDisplayName();
			}

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return menu.createMenu(syncId, inventory, user);
			}

			@Override
			public byte[] getScreenOpeningData(ServerPlayerEntity user) {
				PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
				menu.writeScreenOpeningData(user, buf);
				byte[] data = new byte[buf.readableBytes()];
				buf.readBytes(data);
				return data;
			}
		});
	}

//#else
	public static <T extends ScreenHandler> ScreenHandlerType<T> menu(BufMenuFactory<T> factory) {
		return new ExtendedScreenHandlerType<>((syncId, inventory, buf) -> factory.create(syncId, inventory, buf));
	}

	public static void openMenu(PlayerEntity player, NamedScreenHandlerFactory factory) {
		if (!(factory instanceof ModMenuFactory menu)) {
			player.openHandledScreen(factory);
			return;
		}
		player.openHandledScreen(new ExtendedScreenHandlerFactory() {
			@Override
			public Text getDisplayName() {
				return menu.getDisplayName();
			}

			@Override
			public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity user) {
				return menu.createMenu(syncId, inventory, user);
			}

			@Override
			public void writeScreenOpeningData(ServerPlayerEntity user, PacketByteBuf buf) {
				menu.writeScreenOpeningData(user, buf);
			}
		});
	}

//#endif
	public static void onUseBlock(UseBlockHandler handler) {
		UseBlockCallback.EVENT.register(handler::use);
	}

	public static void onBeforeBreak(BreakHandler handler) {
		PlayerBlockBreakEvents.BEFORE.register(handler::canBreak);
	}

	public static void onServerStarting(Consumer<MinecraftServer> action) {
		ServerLifecycleEvents.SERVER_STARTING.register(action::accept);
	}

	public static void onServerStopped(Consumer<MinecraftServer> action) {
		ServerLifecycleEvents.SERVER_STOPPED.register(action::accept);
	}

	private Platform() {}
}
