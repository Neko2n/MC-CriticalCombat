package dev.nekotune.critical_combat.server;

import java.util.WeakHashMap;

import javax.annotation.Nullable;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.platform.PlatformNetwork;
import dev.nekotune.critical_combat.shared.HitEffect.HitFXPayload;
import dev.nekotune.critical_combat.shared.HitEffect;
import dev.nekotune.critical_combat.shared.SwingEffect;
import dev.nekotune.critical_combat.shared.SwingEffect.SwingFXPayload;
import dev.nekotune.critical_combat.shared.WeaponType;
import dev.nekotune.critical_combat.shared.extensions.CCPlayer_;
import dev.nekotune.critical_combat.shared.extensions.CCPlayer_.ChargeTracker.StartChargingPayload;
import dev.nekotune.critical_combat.shared.extensions.CCPlayer_.ChargeTracker.StopChargingPayload;
import dev.nekotune.critical_combat.shared.extensions.CCItem_;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public final class ServerNetworkHandler {

    private static final RateLimiter swingFXRateLimiter = new RateLimiter(4);
    private static final RateLimiter hitFXRateLimiter = new RateLimiter(4);

    public static void registerPayloadHandlers() {
        final PlatformNetwork network = Platform.get().network();
        network.register$C2S(SwingFXPayload.TYPE, SwingFXPayload.STREAM_CODEC,
                ServerNetworkHandler::handleSwingFXPayload);
        network.register$C2S(HitFXPayload.TYPE, HitFXPayload.STREAM_CODEC,
                ServerNetworkHandler::handleHitFXPayload);
        network.register$C2S(StartChargingPayload.TYPE, StartChargingPayload.STREAM_CODEC,
                (payload, sender) -> CCPlayer_.get(sender).chargeTracker.startCharging());
        network.register$C2S(StopChargingPayload.TYPE, StopChargingPayload.STREAM_CODEC,
                (payload, sender) -> CCPlayer_.get(sender).chargeTracker.stopCharging());
    }

    private static void handleHitFXPayload(final HitFXPayload payload, final ServerPlayer sender) {
        hitFXRateLimiter.pcall(sender, () -> {
            final ItemStack weaponItem = CCPlayer_.get(sender).player.getWeaponItem();
            final CCItem_ ccitem = CCItem_.get(weaponItem.getItem());
            final @Nullable WeaponType heldWeaponType = ccitem.getWeaponType();
            if (heldWeaponType != null) {
                final HitEffect hitEffect = heldWeaponType.effects.hit();
                if (hitEffect != null) {
                    final @Nullable Entity hitEntity = sender.serverLevel()
                            .getEntity(payload.hitEntityId());
                    if (hitEntity != null)
                        hitEffect.play(null, hitEntity);
                }
            }
        });
    }

    private static void handleSwingFXPayload(final SwingFXPayload payload, final ServerPlayer sender) {
        swingFXRateLimiter.pcall(sender, () -> {
            final ItemStack weaponItem = CCPlayer_.get(sender).player.getWeaponItem();
            final CCItem_ ccitem = CCItem_.get(weaponItem.getItem());
            final @Nullable WeaponType heldWeaponType = ccitem.getWeaponType();
            if (heldWeaponType != null) {
                final SwingEffect swingEffect = heldWeaponType.effects.swing();
                if (swingEffect != null) {
                    swingEffect.play(sender);
                }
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
