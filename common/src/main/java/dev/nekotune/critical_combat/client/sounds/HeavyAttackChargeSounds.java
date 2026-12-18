package dev.nekotune.critical_combat.client.sounds;

import javax.annotation.Nullable;

import dev.nekotune.critical_combat.common.core.content.registry.CCSoundEvents;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class HeavyAttackChargeSounds {
    
    private static boolean chargeSoundPlayed = false;
    private static boolean overchargeSoundPlayed = false;

    /**
     * Updates the heavy attack charging sounds
     */
    public static void tick(final Minecraft minecraft) {
        final @Nullable LocalPlayer player = minecraft.player;
        if (player == null)
            return;
        final CCPlayer_ ccplayer = CCPlayer_.get(player);
        if (!ccplayer.attackCharge.isCharging()) {
            HeavyAttackChargeSounds.chargeSoundPlayed = false;
            HeavyAttackChargeSounds.overchargeSoundPlayed = false;
            return;
        }
        if (!HeavyAttackChargeSounds.chargeSoundPlayed
                && ccplayer.attackCharge.shouldSwing()) {
            player.playSound(CCSoundEvents.HEAVY_CHARGE_SWING.get(), 1f, 1f);
            HeavyAttackChargeSounds.chargeSoundPlayed = true;
        }
        if (!HeavyAttackChargeSounds.overchargeSoundPlayed
                && ccplayer.attackCharge.shouldCrit()) {
            player.playSound(CCSoundEvents.HEAVY_CHARGE_CRIT.get(), 1f, 1f);
            HeavyAttackChargeSounds.overchargeSoundPlayed = true;
        }
    }

    private HeavyAttackChargeSounds() {
    }
}
