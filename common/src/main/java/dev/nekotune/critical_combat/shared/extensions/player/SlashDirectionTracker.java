package dev.nekotune.critical_combat.shared.extensions.player;

import net.minecraft.world.InteractionHand;

/**
 * Tracks the player's slashing direction
 */
public final class SlashDirectionTracker {
    private static final int RAPID_SWING_WINDOW_TICKS = 10;

    // private final CCPlayer_ ccplayer;
    private long lastSlashTick = -RAPID_SWING_WINDOW_TICKS - 1L;
    private boolean isSlashFlipped = false;
    private InteractionHand lastSwung = InteractionHand.MAIN_HAND;

    public SlashDirectionTracker(final CCPlayer_ ccplayer) {
        // this.ccplayer = ccplayer;
    }

    /**
     * @return Whether the player's next slash should be flipped
     */
    public boolean isSlashFlipped() {
        return this.isSlashFlipped;
    }

    /**
     * @see CCPlayer_#swing
     */
    public void update(final InteractionHand swung, final long now) {
        if (this.lastSwung == swung) {
            this.isSlashFlipped = (now - this.lastSlashTick <= RAPID_SWING_WINDOW_TICKS)
                    && !this.isSlashFlipped();
        } else {
            this.isSlashFlipped = swung == InteractionHand.OFF_HAND;
        }
        this.lastSwung = swung;
        this.lastSlashTick = now;
    }
}