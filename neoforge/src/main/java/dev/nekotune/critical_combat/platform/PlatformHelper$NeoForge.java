package dev.nekotune.critical_combat.platform;

import java.util.Objects;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

public final class PlatformHelper$NeoForge implements Platform.IPlatformHelper {

    public final IEventBus eventBus;
    public final ModContainer container;

    public PlatformHelper$NeoForge(final IEventBus eventBus, final ModContainer container) {
        this.eventBus = eventBus;
        this.container = container;
    }

    @Override
    public boolean isModLoaded(final String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
    }

    @Override
    public Environment getEnvironmentType() {
        return switch (FMLLoader.getDist()) {
            case CLIENT -> Environment.CLIENT;
            case DEDICATED_SERVER -> Environment.DEDICATED_SERVER;
        };
    }

    @Override
    public <T> Registry<T> createRegistry(final ResourceKey<Registry<T>> key) {
        final IEventBus modBus = Objects.requireNonNull(this.container.getEventBus());
        final Registry<T> registry = new RegistryBuilder<>(key).sync(true).create();
        modBus.addListener(NewRegistryEvent.class, event -> event.register(registry));
        return registry;
    }

    @Override
    public <T> void createDynamicRegistry(final ResourceKey<Registry<T>> key, final Codec<T> codec) {
        final IEventBus modBus = Objects.requireNonNull(this.container.getEventBus());
        modBus.addListener(DataPackRegistryEvent.NewRegistry.class,
                event -> event.dataPackRegistry(key, codec, codec));
    }

    @Override
    public <T> RegistryProvider<T> openRegistry(final Supplier<Registry<T>> registry) {
        final IEventBus modBus = Objects.requireNonNull(this.container.getEventBus());
        return new RegistryProvider$NeoForge<>(registry, modBus);
    }

    @Override
    public PlatformEvents events() {
        return PlatformEvents$NeoForge.get();
    }

    @Override
    public PlatformNetwork network() {
        return PlatformNetwork$NeoForge.get();
    }
}
