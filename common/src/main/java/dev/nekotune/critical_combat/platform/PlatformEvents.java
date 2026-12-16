package dev.nekotune.critical_combat.platform;

import java.util.function.Function;

import com.mojang.brigadier.CommandDispatcher;

import dev.nekotune.javautils.types.event.IEventHook;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;

public interface PlatformEvents {

    public IEventHook<DatapackSyncEvent$Payload> onDatapackSyncEvent();

    public IEventHook<RegisterCommandsEvent$Payload> onRegisterCommandsEvent();

    public IEventHook<RegisterReloadListenersEvent$Payload> onRegisterReloadListenersEvent();

    public static record DatapackSyncEvent$Payload(
            ServerPlayer player) {
    }

    public static record RegisterCommandsEvent$Payload(
            CommandDispatcher<CommandSourceStack> dispatcher,
            CommandBuildContext context) {
    }

    public static record RegisterReloadListenersEvent$Payload(Registrar registrar) {
        public static interface Registrar {
            void register(final ResourceLocation id,
                    final Function<HolderLookup.Provider, SimplePreparableReloadListener<?>> factory);
        }
    }
}
