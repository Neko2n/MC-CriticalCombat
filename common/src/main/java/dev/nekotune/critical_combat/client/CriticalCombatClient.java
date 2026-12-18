package dev.nekotune.critical_combat.client;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import dev.nekotune.critical_combat.client.definition.SlashParticle;
import dev.nekotune.critical_combat.client.sounds.HeavyAttackChargeSounds;
import dev.nekotune.critical_combat.mixin.minecraft.client.MinecraftMixin;
import dev.nekotune.critical_combat.platform.client.ClientPlatform;
import dev.nekotune.critical_combat.platform.client.ClientPlatformEvents.RegisterParticleProvidersEvent$Payload;
import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.core.content.registry.CCParticleTypes;
import net.minecraft.client.Minecraft;

public final class CriticalCombatClient {

    private static final CompletableFuture<Void> MOD_LOADED = new CompletableFuture<>();

    public static CompletionStage<Void> onModLoaded() {
        return MOD_LOADED.minimalCompletionStage();
    }

    public static void init() {

        // Register client network payload handlers
        ClientNetworkHandler.registerPayloadHandlers();

        // Register particle providers
        ClientPlatform.get().events().onRegisterParticleProvidersEvent()
                .subscribe(CriticalCombatClient::registerParticleProviders);

        MOD_LOADED.complete(null);
    }

    /**
     * @see MinecraftMixin#critical_combat$tickClient
     */
    public static void tick(final Minecraft minecraft) {
        if (CCConfig.HEAVY_CHARGE_SOUNDS.get())
            HeavyAttackChargeSounds.tick(minecraft);
    }

    private static void registerParticleProviders(final RegisterParticleProvidersEvent$Payload payload) {
        payload.register(CCParticleTypes.SMALL_SLASH.get(),
                sprites -> new SlashParticle.Provider(sprites, 0.4f, 4));
        payload.register(CCParticleTypes.SLASH.get(),
                sprites -> new SlashParticle.Provider(sprites, 0.4f, 4));
        payload.register(CCParticleTypes.SPEAR_STAB.get(),
                sprites -> new SlashParticle.Provider(sprites, 0.4f, 4));
    }

    private CriticalCombatClient() {
    }
}
