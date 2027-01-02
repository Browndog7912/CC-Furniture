package com.ccfurniture.platform;

import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemGroup;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.world.World;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.nio.file.Path;
import java.util.function.Consumer;

/** NeoForge side of everything the shared code needs from a mod loader. */
public final class Platform {
	public static boolean isModLoaded(String id) {
		return ModList.get().isLoaded(id);
	}

	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	public static ItemGroup.Builder itemGroup() {
		return ItemGroup.builder();
	}

	public static <T extends BlockEntity> BlockEntityType<T> blockEntity(BlockEntityMaker<T> maker, Block... blocks) {
		return BlockEntityType.Builder.<T>create(maker::create, blocks).build(null);
	}

	public static <T extends ScreenHandler> ScreenHandlerType<T> menu(BufMenuFactory<T> factory) {
		return IMenuTypeExtension.create((syncId, inventory, buf) -> factory.create(syncId, inventory, buf));
	}

	public static void openMenu(PlayerEntity player, NamedScreenHandlerFactory factory) {
		if (factory instanceof ModMenuFactory menu && player instanceof ServerPlayerEntity serverPlayer) {
			serverPlayer.openMenu(factory, buf -> menu.writeScreenOpeningData(serverPlayer, buf));
		} else {
			player.openHandledScreen(factory);
		}
	}

	public static void onUseBlock(UseBlockHandler handler) {
		NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickBlock.class, event -> {
			ActionResult result = handler.use(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
			if (result != ActionResult.PASS) {
				event.setCanceled(true);
				event.setCancellationResult(result);
			}
		});
	}

	public static void onBeforeBreak(BreakHandler handler) {
		NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, event -> {
			if (!(event.getLevel() instanceof World world)) return;
			if (!handler.canBreak(world, event.getPlayer(), event.getPos(), event.getState(),
					world.getBlockEntity(event.getPos()))) {
				event.setCanceled(true);
			}
		});
	}

	public static void onServerStarting(Consumer<MinecraftServer> action) {
		NeoForge.EVENT_BUS.addListener(ServerStartingEvent.class, event -> action.accept(event.getServer()));
	}

	public static void onServerStopped(Consumer<MinecraftServer> action) {
		NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> action.accept(event.getServer()));
	}

	private Platform() {}
}
