package dev.nekotune.critical_combat.common.server;

import java.util.Optional;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.platform.PlatformNetwork;
import dev.nekotune.critical_combat.common.core.definition.HitEffect;
import dev.nekotune.critical_combat.common.core.definition.HitEffect.HitFXPayload;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import dev.nekotune.critical_combat.common.core.extension.player.PlayerHand;
import dev.nekotune.critical_combat.common.core.extension.player.AttackChargeTracker.StartChargingPayload;
import dev.nekotune.critical_combat.common.core.extension.player.AttackChargeTracker.StopChargingPayload;
import dev.nekotune.critical_combat.common.core.extension.player.PlayerHand.SwingPayload;
import dev.nekotune.critical_combat.common.core.definition.WeaponCapability;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public final class ServerNetworkHandler {

    private static final RateLimiter hitFXRateLimiter = new RateLimiter(4);

    public static void registerPayloadHandlers() {
        final PlatformNetwork network = Platform.get().network();
        network.register$C2S(SwingPayload.TYPE, SwingPayload.STREAM_CODEC,
                ServerNetworkHandler::handleSwingPayload);
        network.register$C2S(HitFXPayload.TYPE, HitFXPayload.STREAM_CODEC,
                ServerNetworkHandler::handleHitFXPayload);
        network.register$C2S(StartChargingPayload.TYPE, StartChargingPayload.STREAM_CODEC,
                (payload, sender) -> CCPlayer_.get(sender).attackCharge.start());
        network.register$C2S(StopChargingPayload.TYPE, StopChargingPayload.STREAM_CODEC,
                (payload, sender) -> CCPlayer_.get(sender).attackCharge.stop());
    }

    private static void handleSwingPayload(final SwingPayload payload, final ServerPlayer sender) {
        final CCPlayer_ ccplayer = CCPlayer_.get(sender);
        final PlayerHand hand = payload.offhand()
                ? ccplayer.offhand
                : ccplayer.mainhand;
        hand.trySwing(payload.swingType());
    }

    private static void handleHitFXPayload(final HitFXPayload payload, final ServerPlayer sender) {
        hitFXRateLimiter.pcall(sender, () -> {
            final ItemStack weaponItem = sender.getItemInHand(CCPlayer_.get(sender).lastSwingHand());
            final CCItem_ ccitem = CCItem_.get(weaponItem.getItem());
            final @Nullable WeaponCapability heldWeaponCapability = ccitem.asWeapon();
            if (heldWeaponCapability != null) {
                final Optional<HitEffect> hitEffect = heldWeaponCapability.effects().hit();
                hitEffect.ifPresent(effect -> {
                    final @Nullable Entity hitEntity = sender.serverLevel()
                            .getEntity(payload.hitEntityId());
                    if (hitEntity != null)
                        effect.play(null, hitEntity);
                });
            }
        });
    }

    private ServerNetworkHandler() {
    }

    private static final class RateLimiter {

        private final WeakHashMap<ServerPlayer, Integer> lastCallTicks = new WeakHashMap<>();
        private final int maxRateTicks;

        public RateLimiter(final int maxRateTicks) {
            this.maxRateTicks = maxRateTicks;
        }

        public boolean pcall(final ServerPlayer liable, final Runnable runnable) {
            final int lastCallTick = lastCallTicks.getOrDefault(liable, 0);
            final int now = liable.server.getTickCount();
            lastCallTicks.put(liable, now);
            if (now - lastCallTick < this.maxRateTicks)
                return false;
            runnable.run();
            return true;
        }
    }
}
