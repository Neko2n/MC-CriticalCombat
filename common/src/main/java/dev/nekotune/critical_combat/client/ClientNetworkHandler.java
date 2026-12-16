package dev.nekotune.critical_combat.client;

import javax.annotation.Nullable;

import dev.nekotune.critical_combat.CriticalCombat;
import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.shared.definition.HitEffect.HitFXBroadcastPayload;
import dev.nekotune.critical_combat.shared.definition.SwingEffect.SwingFXBroadcastPayload;
import dev.nekotune.critical_combat.shared.extensions.CCItem_;
import dev.nekotune.critical_combat.shared.extensions.CCItem_.MappingsBroadcastPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.Entity;

public interface ClientNetworkHandler {
    
    public static void registerPayloadHandlers() {
        Platform.get().network().register$S2C(MappingsBroadcastPayload.TYPE, MappingsBroadcastPayload.STREAM_CODEC,
                ClientNetworkHandler::handleMappingsBroadcastPayload);
        Platform.get().network().register$S2C(SwingFXBroadcastPayload.TYPE, SwingFXBroadcastPayload.STREAM_CODEC,
                ClientNetworkHandler::handleSwingFXBroadcastPayload);
        Platform.get().network().register$S2C(HitFXBroadcastPayload.TYPE, HitFXBroadcastPayload.STREAM_CODEC,
                ClientNetworkHandler::handleHitFXBroadcastPayload);
    }

    private static void handleMappingsBroadcastPayload(final MappingsBroadcastPayload payload) {
        CriticalCombat.LOG.debug("Received WeaponCapability mappings payload: {}", payload.mappings());
        final @Nullable ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            final RegistryAccess registries = level.registryAccess();
            CCItem_.setMappings(payload.mappings(), registries);
        }
    }

    private static void handleSwingFXBroadcastPayload(final SwingFXBroadcastPayload payload) {
        final @Nullable ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            final @Nullable Entity entity = level.getEntity(payload.entityId());
            if (entity != null) {
                payload.swingEffect().play(entity);
            }
        }
    }

    private static void handleHitFXBroadcastPayload(final HitFXBroadcastPayload payload) {
        final Minecraft minecraft = Minecraft.getInstance();
        final @Nullable ClientLevel level = minecraft.level;
        if (level != null) {
            final @Nullable Entity entity = level.getEntity(payload.hitEntityId());
            if (entity != null) {
                payload.hitEffect().play(minecraft.player, entity);
            }
        }
    }
}
