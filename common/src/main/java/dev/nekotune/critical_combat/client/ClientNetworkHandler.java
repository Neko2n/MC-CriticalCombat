package dev.nekotune.critical_combat.client;

import javax.annotation.Nullable;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.common.core.definition.HitEffect.HitFXBroadcastPayload;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import dev.nekotune.critical_combat.common.core.extension.CCItem_.MappingsBroadcastPayload;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import dev.nekotune.critical_combat.common.core.extension.player.PlayerHand;
import dev.nekotune.critical_combat.common.core.extension.player.PlayerHand.SwingBroadcastPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public interface ClientNetworkHandler {

    public static void registerPayloadHandlers() {
        final var network = Platform.get().network();
        network.register$S2C(MappingsBroadcastPayload.TYPE, MappingsBroadcastPayload.STREAM_CODEC,
                ClientNetworkHandler::handleMappingsBroadcastPayload);
        network.register$S2C(SwingBroadcastPayload.TYPE, SwingBroadcastPayload.STREAM_CODEC,
                ClientNetworkHandler::handleSwingBroadcastPayload);
        network.register$S2C(HitFXBroadcastPayload.TYPE, HitFXBroadcastPayload.STREAM_CODEC,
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

    private static void handleSwingBroadcastPayload(final SwingBroadcastPayload payload) {
        final Minecraft minecraft = Minecraft.getInstance();
        final @Nullable ClientLevel level = minecraft.level;
        if (level != null) {
            final @Nullable Entity entity = level.getEntity(payload.entityId());
            if (entity != null
                    && entity instanceof final Player player
                    && !player.isLocalPlayer()) {
                final CCPlayer_ ccplayer = CCPlayer_.get(player);
                final PlayerHand hand = payload.offhand()
                        ? ccplayer.offhand
                        : ccplayer.mainhand;
                hand.trySwing(payload.swingType());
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
