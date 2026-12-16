package dev.nekotune.critical_combat.shared.extensions.player;

import dev.nekotune.critical_combat.CCConfig;
import dev.nekotune.critical_combat.CriticalCombat;
import net.minecraft.SharedConstants;

/**
 * Tracks the "heat" of the player's attacks.
 * Heat is a scaling value used for spam-type weapons.
 */
public final class AttackHeatTracker {

    private final CCPlayer_ ccplayer;

    private float heatClientTracker = 0.0f;

    public AttackHeatTracker(final CCPlayer_ ccplayer) {
        this.ccplayer = ccplayer;
    }

    /**
     * @return The player's current attack heat value.
     *         0 = no heat, 1 = maximum heat.
     */
    public float get() {
        if (this.ccplayer.player.isLocalPlayer())
            return this.heatClientTracker;
        return this.ccplayer.player.getEntityData()
                .get(this.ccplayer.synchedData.attackHeat());
    }

    /**
     * Adds heat to the player's current attack heat value.
     * @param amount The amount of heat to add. Can be negative to remove heat.
     * @implNote The final heat value is clamped between [0, 1].
     * @implNote Clients can only call this method for themselves.
     */
    public void add(final float amount) {
        this.set(this.get() + amount);
    }

    /**
     * Directly sets the player's current attack heat value.
     * @param heat The new heat value. Should be between [0, 1].
     * @implNote The final heat value is clamped between [0, 1].
     * @implNote Clients can only call this method for themselves.
     */
    public void set(float heat) {
        heat = Math.clamp(heat, 0f, 1f);
        if (this.ccplayer.player.isLocalPlayer()) {
            this.heatClientTracker = heat;
        } else if (!this.ccplayer.player.level().isClientSide()) {
            this.ccplayer.player.getEntityData()
                    .set(this.ccplayer.synchedData.attackHeat(), heat);
        } else {
            CriticalCombat.LOG.error("Attempted to set attack heat for non-local client player.",
                    new IllegalStateException());
        }
    }

    /**
     * @see CCPlayer_#tick
     */
    public void tick() {

        // Drain attack heat passively over time
        final float dt = CCConfig.HEAT_DRAIN.get().floatValue();
        final float heatLoss = dt / SharedConstants.TICKS_PER_SECOND;
        this.add(-heatLoss);
    }
}
