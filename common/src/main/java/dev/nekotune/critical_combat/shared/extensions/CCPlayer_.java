package dev.nekotune.critical_combat.shared.extensions;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.nekotune.critical_combat.CCConfig;
import dev.nekotune.critical_combat.CriticalCombat;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.mixin.minecraft.client.MinecraftMixin;
import dev.nekotune.critical_combat.mixin.minecraft.shared.PlayerMixin;
import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.server.ServerNetworkHandler;
import dev.nekotune.critical_combat.shared.SwingEffect;
import dev.nekotune.critical_combat.shared.WeaponType;
import dev.nekotune.critical_combat.util.Effect;
import io.netty.buffer.ByteBuf;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Extended logic appended to Player entities.
 * 
 * @see PlayerMixin
 */
@ParametersAreNonnullByDefault
public final class CCPlayer_ {

    /**
     * @see PlayerMixin#critical_combat$hookDefineSynchedData
     */
    public static void defineSynchedData(final SynchedEntityData.Builder builder, final SynchedData synchedData) {
        builder.define(synchedData.attackHeat(), 0f);
        builder.define(synchedData.blockingStrength(), 1f);
        builder.define(synchedData.attackCharge(), 0f);
    }

    /**
     * Returns the extension associated with the given player.
     * 
     * @param player The player to get the extension for
     * @return CCPlayer extension for the given player
     */
    @SuppressWarnings("unchecked")
    public static CCPlayer_ get(final Player player) {
        return ((ClassExtensionMixin<CCPlayer_>) player).critical_combat$getExtension();
    }

    public final Player player;
    public final SynchedData synchedData;

    public final SlashTracker slashTracker = new SlashTracker(this);
    public final BlockingTracker blockingTracker = new BlockingTracker(this);
    public final ChargeTracker chargeTracker = new ChargeTracker(this);
    public final EnumMap<InteractionHand, HandTracker> handTrackers = new EnumMap<>(Map.of(
            InteractionHand.MAIN_HAND, new HandTracker(this, InteractionHand.MAIN_HAND),
            InteractionHand.OFF_HAND, new HandTracker(this, InteractionHand.OFF_HAND)));

    private int combatWearCooldownTicks = 0;
    private int swingFXCooldownTicks = 0;

    public CCPlayer_(final Player player, final SynchedData synchedData) {
        this.player = player;
        this.synchedData = synchedData;
    }

    /**
     * @return The player's current "heat" (% damage with LIGHT-type weapons)
     */
    public float getAttackHeat() {
        return this.player.getEntityData().get(this.synchedData.attackHeat());
    }

    private void setAttackHeat(final float heat) {
        if (!this.player.level().isClientSide)
            this.player.getEntityData().set(this.synchedData.attackHeat(), heat);
    }

    /**
     * @return False if the offhand should be unusable, true normally.
     */
    public boolean isOffhandEnabled() {
        final ItemStack mainHandItem = this.player.getMainHandItem();
        if (!mainHandItem.isEmpty()
                && CCItemStack_.get(mainHandItem).isTwoHanded())
            return false;
        final ItemStack offHandItem = this.player.getInventory().offhand.get(0);
        if (!offHandItem.isEmpty()
                && CCItemStack_.get(offHandItem).isTwoHanded())
            return false;
        return true;
    }

    public boolean canAttack() {
        return CCConfig.CAN_ATTACK_ON_COOLDOWN.get()
                || player.getAttackStrengthScale(0f) >= 0.8f;
    }

    /**
     * @see PlayerMixin#critical_combat$hookTick
     */
    public void tick(final CallbackInfo ci) {

        this.blockingTracker.tick();

        this.chargeTracker.tick();

        this.handTrackers.forEach((hand, tracker) -> tracker.tick());

        // Drain attack heat passively over time
        final float heatLoss = CCConfig.HEAT_DRAIN.get().floatValue() / SharedConstants.TICKS_PER_SECOND;
        this.setAttackHeat(Math.clamp(this.getAttackHeat() - heatLoss, 0f, 1f));

        this.combatWearCooldownTicks = Math.max(this.combatWearCooldownTicks - 1, 0);
        this.swingFXCooldownTicks = Math.max(this.swingFXCooldownTicks - 1, 0);

        // Drain blocking strength while holding block
        if (this.player.isBlocking()) {
            final @Nullable ItemStack blockingItem = this.blockingTracker.lastBlockItem;
            final @Nullable WeaponType heldWeaponType = blockingItem != null
                    ? CCItem_.get(blockingItem.getItem()).getWeaponType()
                    : null;
            final float blockingTimerSeconds = heldWeaponType == WeaponType.BLADE
                    ? CCConfig.BLADE_BLOCK_TIMER.get().floatValue()
                    : CCConfig.SHIELD_BLOCK_TIMER.get().floatValue();
            this.blockingTracker.blockingStrengthDrainPerTick = blockingTimerSeconds == 0f
                    ? 0f
                    : 1f / (blockingTimerSeconds * SharedConstants.TICKS_PER_SECOND);
        } else {
            this.blockingTracker.blockingStrengthDrainPerTick = 0f;
        }
    }

    /**
     * @see PlayerMixin#critical_combat$hookAttack
     */
    public void attack(final Entity target, final CallbackInfo ci) {
        final boolean notReady = this.chargeTracker.canCharge()
                ? this.chargeTracker.getAttackCharge() < 0.8f
                : !CCConfig.CAN_ATTACK_ON_COOLDOWN.get()
                        && this.player.getAttackStrengthScale(0f) < 0.8f;
        if (notReady) {
            ci.cancel();
            return;
        }

        final boolean canAttack = target.isAttackable()
                && !target.skipAttackInteraction(this.player);
        if (canAttack) {
            if (target instanceof LivingEntity) {
                final CCItem_ ccitem = CCItem_.get(this.player.getWeaponItem().getItem());
                final @Nullable WeaponType heldWeaponType = ccitem.getWeaponType();
                if (heldWeaponType != null) {

                    // Accrue heat when attacking mobs with LIGHT-weapons
                    if (heldWeaponType == WeaponType.LIGHT) {
                        float heatGain = CCConfig.HEAT_PER_HIT.get().floatValue();
                        if (heldWeaponType.shouldCrit(this.player, target))
                            heatGain *= 2f;
                        this.setAttackHeat(Math.clamp(this.getAttackHeat() + heatGain, 0f, 1f));
                    }

                    // Play weapon-specific hit effects
                    final @Nullable Effect<?> hitEffect = heldWeaponType.effects.hit();
                    if (hitEffect != null) {
                        final @Nullable Effect.Sound hitSound = hitEffect.getSound();
                        if (hitSound != null) {
                            hitSound.play(this.player.level(), player,
                                    new Vec3(target.getX(), target.getY(), target.getZ()),
                                    player.getSoundSource());
                        }
                        final @Nullable Effect.Particle<?> hitParticle = hitEffect.getParticle();
                        if (hitParticle != null) {
                            // hitParticle.play(this.player.level(), null, null, null);
                        }
                    }
                }
            }
        }
    }

    /**
     * Only runs on the server-side due to how {@link Player#hurt} works
     * 
     * @see PlayerMixin#critical_combat$hookHurt
     */
    public void hurt(final DamageSource source, final float amount,
            final CallbackInfoReturnable<Boolean> cir) {

        // Reset heat when you take damage
        if (cir.getReturnValue()) {
            if (CCConfig.HEAT_RESETS_ON_HURT.get())
                this.setAttackHeat(0f);
        }
    }

    /**
     * @see MinecraftMixin#critical_combat$hookSwing
     */
    public void swing(final boolean isMining, final CallbackInfoReturnable<Boolean> cir) {
        final ItemStack heldItem = this.player.getMainHandItem();
        final CCItem_ ccitem = CCItem_.get(heldItem.getItem());
        final @Nullable WeaponType heldWeaponType = ccitem.getWeaponType();
        if (heldWeaponType != null && !isMining) {
            if (this.swingFXCooldownTicks == 0) {
                final Level level = this.player.level();
                this.slashTracker.update(level.getGameTime());
                final @Nullable SwingEffect swingEffect = heldWeaponType.effects.swing();
                if (swingEffect != null) {
                    swingEffect.play(this.player);
                }
                final boolean isLocalClient = this.player.isLocalPlayer() && level.isClientSide();
                this.swingFXCooldownTicks = isLocalClient ? 1 : 4;
            }
        }
    }

    /**
     * Starts a cooldown preventing the player's items from losing durability
     * when attacking enemies.
     * 
     * @param cooldownTicks Number of ticks to prevent durability damage for
     */
    public void setCombatWearCooldown(final int cooldownTicks) {
        this.combatWearCooldownTicks = cooldownTicks;
    }

    /**
     * @return True if items should be able to take durability damage from attacking
     *         enemies (if {@link CCPlayer_#combatWearCooldownTicks} == 0)
     */
    public boolean shouldApplyCombatWear() {
        return this.combatWearCooldownTicks == 0;
    }

    /**
     * Only runs on the server-side due to how {@link Player#hurt} works
     * 
     * @see PlayerMixin#critical_combat$hookHurtCurrentlyUsedShield
     */
    public void hurtCurrentlyUsedShield(final float damageAmount, final CallbackInfo ci) {
        final @Nullable ItemStack blockingItem = this.blockingTracker.getLastBlockingItem();
        if (blockingItem == null)
            return;

        final CCItem_ ccitem = CCItem_.get(blockingItem.getItem());
        final @Nullable WeaponType weaponType = ccitem.getWeaponType();
        if (weaponType == WeaponType.BLADE) {
            if (!this.player.level().isClientSide) {
                this.player.awardStat(Stats.ITEM_USED.get(blockingItem.getItem()));
            }

            // Damage the blade item's durability
            if (damageAmount >= 3.0f) {
                final InteractionHand interactionHand = this.player.getUsedItemHand();
                blockingItem.hurtAndBreak(1 + Mth.floor(damageAmount), this.player,
                        Player.getSlotForHand(interactionHand));
                if (blockingItem.isEmpty()) {
                    if (interactionHand == InteractionHand.MAIN_HAND) {
                        this.player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                    } else {
                        this.player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                    }
                    this.player.stopUsingItem();
                    this.player.playSound(SoundEvents.ITEM_BREAK, 0.8f,
                            0.8f + this.player.level().random.nextFloat() * 0.4f);
                }
            }
            ci.cancel();
        }
    }

    /** @see PlayerMixin#critical_combat$hookGetItemBySlot */
    public void getItemBySlot(final EquipmentSlot slot,
            final CallbackInfoReturnable<ItemStack> cir) {
        if (slot == EquipmentSlot.OFFHAND && !this.isOffhandEnabled())
            cir.setReturnValue(ItemStack.EMPTY);
    }

    /**
     * Tracks the player's slashing direction
     */
    public static final class SlashTracker {
        private static final int RAPID_SWING_WINDOW_TICKS = 10;

        // private final CCPlayer_ ccplayer;
        private long lastSlashTick = -RAPID_SWING_WINDOW_TICKS - 1L;
        private boolean isSlashFlipped = false;

        private SlashTracker(final CCPlayer_ ccplayer) {
            // this.ccplayer = ccplayer;
        }

        public boolean isSlashFlipped() {
            return this.isSlashFlipped;
        }

        protected void update(final long now) {
            this.isSlashFlipped = (now - this.lastSlashTick <= RAPID_SWING_WINDOW_TICKS)
                    && !this.isSlashFlipped();
            this.lastSlashTick = now;
        }
    }

    /**
     * Tracks information about the player's block (shielded state)
     */
    public static final class BlockingTracker {
        private static final float REGEN_PER_SECOND = 2f;
        private static final int REGEN_DELAY_TICKS = 20;

        private final CCPlayer_ ccplayer;
        private int blockingTicks = 0;
        private int regenDelayTicks = 0;
        private @Nullable ItemStack lastBlockItem = null;
        private float blockingStrength = 1f;
        protected float blockingStrengthDrainPerTick = 0f;

        private BlockingTracker(final CCPlayer_ ccplayer) {
            this.ccplayer = ccplayer;
        }

        protected void tick() {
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

    public static final class ChargeTracker {

        private final CCPlayer_ ccplayer;
        private boolean isCharging = false;
        private float attackCharge = 0f;

        private ChargeTracker(final CCPlayer_ ccplayer) {
            this.ccplayer = ccplayer;
        }

        public boolean isCharging() {
            return this.isCharging;
        }

        public float getAttackCharge() {
            final Player player = this.ccplayer.player;
            final boolean isRemotePlayer = player.level().isClientSide
                    && !player.isLocalPlayer();
            return isRemotePlayer
                    ? player.getEntityData().get(this.ccplayer.synchedData.attackCharge())
                    : this.attackCharge;
        }

        private void setAttackCharge(final float charge) {
            this.attackCharge = charge;
            final Player player = this.ccplayer.player;
            if (!player.level().isClientSide)
                player.getEntityData().set(this.ccplayer.synchedData.attackCharge(), charge);
        }

        public boolean shouldSwing() {
            return this.getAttackCharge() >= 0.95f;
        }

        public boolean shouldCrit() {
            return this.getAttackCharge() >= 1.95f;
        }

        /**
         * Sets the player's charging state to true.
         * 
         * @implNote If called while the player is already charging,
         *           calls {@link ChargeTracker#stopCharging} first before
         *           starting again.
         */
        public void startCharging() {
            if (ccplayer.chargeTracker.isCharging()) {
                this.stopCharging();
            }
            this.isCharging = true;
            if (this.ccplayer.player.isLocalPlayer())
                Platform.get().network().sendToServer(new StartChargingPayload());
        }

        /**
         * Sets the player's charging state to false and resets
         * their attack charge value if the charging state was true.
         */
        public void stopCharging() {
            if (!ccplayer.chargeTracker.isCharging())
                return;
            if (this.shouldSwing())
                this.setAttackCharge(0f);
            this.isCharging = false;
            if (this.ccplayer.player.isLocalPlayer())
                Platform.get().network().sendToServer(new StopChargingPayload());
        }

        /**
         * @return True if the player is able to charge up their attack.
         */
        public boolean canCharge() {
            final Player player = this.ccplayer.player;
            return WeaponType.HEAVY.contains(player.getMainHandItem().getItem())
                    && !player.isUsingItem()
                    && player.isAlive();
        }

        protected void tick() {
            final Player player = this.ccplayer.player;
            if (!this.canCharge()) {
                if (this.isCharging())
                    this.stopCharging();
                this.setAttackCharge(0f);
                return;
            }
            if (this.isCharging()) {
                final float charge = this.getAttackCharge();
                float delta = 1f / player.getCurrentItemAttackStrengthDelay();
                if (charge > 1f) {
                    delta *= 1.25f;
                }
                this.setAttackCharge(Math.min(charge + delta, 2f));
            } else {
                final float charge = this.getAttackCharge();
                float drain = 2f / player.getCurrentItemAttackStrengthDelay();
                this.setAttackCharge(Math.max(charge - drain, 0f));
            }
        }

        /**
         * @see ServerNetworkHandler
         */
        public static record StartChargingPayload() implements CustomPacketPayload {
            private static final StartChargingPayload INSTANCE = new StartChargingPayload();
            public static final Type<StartChargingPayload> TYPE = new Type<>(
                    ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "charge_start"));
            public static final StreamCodec<ByteBuf, StartChargingPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

            @Override
            public Type<StartChargingPayload> type() {
                return TYPE;
            }
        }

        /**
         * @see ServerNetworkHandler
         */
        public static record StopChargingPayload() implements CustomPacketPayload {
            private static final StopChargingPayload INSTANCE = new StopChargingPayload();
            public static final Type<StopChargingPayload> TYPE = new Type<>(
                    ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "charge_stop"));
            public static final StreamCodec<ByteBuf, StopChargingPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

            @Override
            public Type<StopChargingPayload> type() {
                return TYPE;
            }
        }
    }

    public static final class HandTracker {

        private final CCPlayer_ ccplayer;
        private final InteractionHand hand;
        private float attackStrengthDelay = 0f;
        private int equipTicker = 0;
        private ItemStack lastHeldItem = ItemStack.EMPTY;

        private HandTracker(final CCPlayer_ ccplayer, final InteractionHand hand) {
            this.ccplayer = ccplayer;
            this.hand = hand;
        }

        protected void tick() {
            this.equipTicker++;
            final ItemStack heldItem = this.ccplayer.player.getItemInHand(this.hand);
            if (!HandTracker.sameItemIgnoreDurability(heldItem, this.lastHeldItem)) {
                this.equipTicker = 0;
                this.lastHeldItem = heldItem;
            }
            this.attackStrengthDelay = this.ccplayer.player.getCurrentItemAttackStrengthDelay();
        }

        /**
         * @return The progress of equipping a new item, in the range of 0-1.
         */
        public float getEquipProgress(final float adjustTicks) {
            return Mth.clamp(((float) this.equipTicker + adjustTicks) / this.attackStrengthDelay, 0.0f, 1.0f);
        }

        protected static boolean sameItemIgnoreDurability(final ItemStack a, final ItemStack b) {
            if (!ItemStack.isSameItem(a, b))
                return false;
            final ItemStack a2 = a.copy(), b2 = b.copy();
            a2.remove(DataComponents.DAMAGE);
            b2.remove(DataComponents.DAMAGE);
            return ItemStack.matches(a2, b2);
        }
    }

    public static record SynchedData(
            EntityDataAccessor<Float> attackHeat,
            EntityDataAccessor<Float> blockingStrength,
            EntityDataAccessor<Float> attackCharge) {
    }
}
