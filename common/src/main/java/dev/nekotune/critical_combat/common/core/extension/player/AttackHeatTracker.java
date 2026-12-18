package dev.nekotune.critical_combat.common.core.extension.player;

import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.CriticalCombat;
import net.minecraft.SharedConstants;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.player.Player;

/**
 * Tracks the "heat" of the player's attacks.
 * Heat is a scaling value used for spam-type weapons.
 */
public final class AttackHeatTracker {

    private final CCPlayer_ ccplayer;
    private final EntityDataAccessor<Float> heatValueAccessor;

    private float heatClientTracker = 0.0f;

    public AttackHeatTracker(final CCPlayer_ ccplayer,
            final EntityDataAccessor<Float> heatValueAccessor) {
        this.ccplayer = ccplayer;
        this.heatValueAccessor = heatValueAccessor;
    }

    /**
     * @return The player's current attack heat value.
     *         0 = no heat, 1 = maximum heat.
     */
    public float get() {
        final Player player = this.ccplayer.player;
        if (player.isLocalPlayer())
            return this.heatClientTracker;
        return player.getEntityData().get(this.heatValueAccessor);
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
     * @implNote <code>heat</code> is clamped between [0, 1].
     * @implNote Clients can only call this method for themselves.
     */
    public void set(float heat) {
        heat = Math.clamp(heat, 0f, 1f);
        final Player player = this.ccplayer.player;
        if (player.isLocalPlayer()) {
            this.heatClientTracker = heat;
        } else if (!player.level().isClientSide()) {
            player.getEntityData().set(this.heatValueAccessor, heat);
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
