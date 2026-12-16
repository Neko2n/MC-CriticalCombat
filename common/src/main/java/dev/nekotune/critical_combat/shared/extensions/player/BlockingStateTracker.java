package dev.nekotune.critical_combat.shared.extensions.player;

import javax.annotation.Nullable;

import net.minecraft.SharedConstants;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * Tracks information about the player's block (shielded state)
 */
public final class BlockingStateTracker {
    private static final float REGEN_PER_SECOND = 2f;
    private static final int REGEN_DELAY_TICKS = 20;

    private final CCPlayer_ ccplayer;
    private int blockingTicks = 0;
    private int regenDelayTicks = 0;
    @Nullable ItemStack lastBlockItem = null;
    private float blockingStrength = 1f;
    protected float blockingStrengthDrainPerTick = 0f;

    public BlockingStateTracker(final CCPlayer_ ccplayer) {
        this.ccplayer = ccplayer;
    }

    /**
     * @see CCPlayer_#tick
     */
    public void tick() {
        if (this.ccplayer.player.isBlocking()) {
            this.lastBlockItem = this.ccplayer.player.getUseItem();
            this.blockingTicks = this.ccplayer.player.getTicksUsingItem();
        } else {
            this.lastBlockItem = null;
            this.blockingTicks = 0;
        }

        float blockingStrength = this.ccplayer.player.getEntityData()
                .get(this.ccplayer.synchedData.blockingStrength());
        final float delta = blockingStrength - this.blockingStrength;

        this.regenDelayTicks++;
        if (delta < 0 || this.blockingStrengthDrainPerTick != 0) {
            this.regenDelayTicks = 0;
        } else if (this.regenDelayTicks > REGEN_DELAY_TICKS) {
            blockingStrength += REGEN_PER_SECOND / SharedConstants.TICKS_PER_SECOND;
        }

        blockingStrength = Mth.clamp(blockingStrength - this.blockingStrengthDrainPerTick, 0f, 1f);
        this.blockingStrength = blockingStrength;
        if (!ccplayer.player.level().isClientSide)
            ccplayer.player.getEntityData().set(ccplayer.synchedData.blockingStrength(), blockingStrength);
    }

    /**
     * @return The item the player last used to block, or null if the player isn't
     *         blocking.
     */
    public @Nullable ItemStack getLastBlockingItem() {
        return this.lastBlockItem;
    }

    /**
     * @return The number of ticks elapsed since the player began blocking, or 0 if
     *         they are not blocking.
     */
    public int elapsed() {
        return this.blockingTicks;
    }

    /**
     * @return Whether the player's block is "weak" (should break when hit and
     *         allows 50% damage through).
     */
    public boolean isWeak() {
        return this.getBlockingStrength() == 0f;
    }

    /**
     * @return The strength of the player's block, in the bounds [0, 1].
     */
    public float getBlockingStrength() {
        return this.blockingStrength;
    }

    /**
     * @return The amount of blocking strength lost each tick.
     */
    public float getBlockingStrengthDrainPerTick() {
        return this.blockingStrengthDrainPerTick;
    }
}