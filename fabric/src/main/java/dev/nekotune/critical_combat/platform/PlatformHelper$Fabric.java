package dev.nekotune.critical_combat.platform;

import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.event.registry.FabricRegistryBuilder;
import net.fabricmc.fabric.api.event.registry.RegistryAttribute;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public class PlatformHelper$Fabric implements Platform.IPlatformHelper {

    @Override
    public boolean isModLoaded(final String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public Environment getEnvironmentType() {
        return switch (FabricLoader.getInstance().getEnvironmentType()) {
            case CLIENT -> Environment.CLIENT;
            case SERVER -> Environment.DEDICATED_SERVER;
        };
    }

    @Override
    public <T> Registry<T> createRegistry(final ResourceKey<Registry<T>> key) {
        return FabricRegistryBuilder.createSimple(key)
                .attribute(RegistryAttribute.SYNCED)
                .buildAndRegister();
    }

    @Override
    public <T> void createDynamicRegistry(final ResourceKey<Registry<T>> key, final Codec<T> codec) {
        DynamicRegistries.registerSynced(key, codec);
    }

    @Override
    public <T> RegistryProvider<T> openRegistry(final Supplier<Registry<T>> registry) {
        return new RegistryProvider$Fabric<>(registry);
    }

    @Override
    public PlatformEvents events() {
        return PlatformEvents$Fabric.get();
    }

    @Override
    public PlatformNetwork network() {
        return PlatformNetwork$Fabric.get();
    }
}
