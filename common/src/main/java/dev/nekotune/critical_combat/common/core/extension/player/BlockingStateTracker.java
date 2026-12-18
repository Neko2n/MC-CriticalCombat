package dev.nekotune.critical_combat.common.core.extension.player;

import javax.annotation.Nullable;

import net.minecraft.SharedConstants;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Tracks information about the player's block (shielded state)
 */
public final class BlockingStateTracker {
    private static final float REGEN_PER_SECOND = 2f;
    private static final int REGEN_DELAY_TICKS = 20;

    private final CCPlayer_ ccplayer;
    private final EntityDataAccessor<Float> blockingStrengthAccessor;
    private int blockingTicks = 0;
    private int regenDelayTicks = 0;
    @Nullable
    ItemStack lastBlockItem = null;
    private float blockingStrengthClientTracker = 1f;
    protected float blockingStrengthDrainPerTick = 0f;

    public BlockingStateTracker(final CCPlayer_ ccplayer,
            final EntityDataAccessor<Float> blockingStrengthAccessor) {
        this.ccplayer = ccplayer;
        this.blockingStrengthAccessor = blockingStrengthAccessor;
    }

    /**
     * @see CCPlayer_#tick
     */
    public void tick() {
        final Player player = ccplayer.player;
        if (player.isBlocking()) {
            this.lastBlockItem = player.getUseItem();
            this.blockingTicks = player.getTicksUsingItem();
        } else {
            this.lastBlockItem = null;
            this.blockingTicks = 0;
        }

        float blockingStrength = player.getEntityData()
                .get(this.blockingStrengthAccessor);
        final float delta = blockingStrength - this.blockingStrengthClientTracker;

        this.regenDelayTicks++;
        if (delta < 0 || this.blockingStrengthDrainPerTick != 0) {
            this.regenDelayTicks = 0;
        } else if (this.regenDelayTicks > REGEN_DELAY_TICKS) {
            blockingStrength += REGEN_PER_SECOND / SharedConstants.TICKS_PER_SECOND;
        }

        final float unclamped = blockingStrength - this.blockingStrengthDrainPerTick;
        this.setBlockingStrength(unclamped);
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
        return this.blockingStrengthClientTracker;
    }

    /**
     * Sets the strength of the player's block.
     * 
     * @param strength The strength value to set
     * @implNote <code>strength</code> is clamped between [0, 1]
     */
    public void setBlockingStrength(float strength) {
        strength = Mth.clamp(strength, 0f, 1f);
        final Player player = this.ccplayer.player;
        this.blockingStrengthClientTracker = strength;
        if (!player.level().isClientSide())
            player.getEntityData().set(this.blockingStrengthAccessor, strength);
    }

    /**
     * @return The amount of blocking strength lost each tick.
     */
    public float getBlockingStrengthDrainPerTick() {
        return this.blockingStrengthDrainPerTick;
    }
}