package dev.nekotune.critical_combat.common.core.extension.player;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.mixin.minecraft.client.MinecraftMixin;
import dev.nekotune.critical_combat.mixin.minecraft.common.PlayerMixin;
import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.core.definition.WeaponCapability;
import dev.nekotune.critical_combat.common.core.extension.CCItemStack_;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import net.minecraft.SharedConstants;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Extended logic appended to Player entities.
 * 
 * @see PlayerMixin
 */
@ParametersAreNonnullByDefault
public final class CCPlayer_ {

    public static final int DUAL_WIELD_FLIP_WINDOW_TICKS = 10;

    /**
     * @see PlayerMixin#critical_combat$hookDefineSynchedData
     */
    public static void defineSynchedData(final SynchedEntityData.Builder builder, final SynchedData synchedData) {
        builder.define(synchedData.attackHeat(), 0f);
        builder.define(synchedData.blockingStrength(), 1f);
        builder.define(synchedData.isCharging(), false);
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

    public final BlockingStateTracker blockingState;
    public final AttackHeatTracker attackHeat;
    public final AttackChargeTracker attackCharge;
    public final PlayerHand mainhand = new PlayerHand(this, InteractionHand.MAIN_HAND);
    public final PlayerHand offhand = new PlayerHand(this, InteractionHand.OFF_HAND);

    private int combatWearCooldownTicks = 0;
    private int dualWieldFlipTicks = 0;
    private InteractionHand lastSwingHand = InteractionHand.MAIN_HAND;
    private @Nullable PlayerHand pendingAttackHand = null;
    private @Nullable PlayerHand attackingHand = null;
    private float attackStrength = 1f;

    public CCPlayer_(final Player player, final SynchedData synchedData) {
        this.player = player;

        this.blockingState = new BlockingStateTracker(this, synchedData.blockingStrength());
        this.attackHeat = new AttackHeatTracker(this, synchedData.attackHeat());
        this.attackCharge = new AttackChargeTracker(this, synchedData.isCharging());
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

    public boolean canSwing(final PlayerHand.Swing.Type swingType) {
        return this.mainhand.canSwing(swingType)
                || this.offhand.canSwing(swingType);
    }

    public boolean isDualWielding() {
        final Item offhandItem = this.player.getOffhandItem().getItem();
        final @Nullable WeaponCapability offhandWeapon = CCItem_.get(offhandItem).asWeapon();
        return this.isOffhandEnabled()
                && offhandWeapon != null
                && offhandWeapon.canOffhand();
    }

    public InteractionHand lastSwingHand() {
        return this.lastSwingHand;
    }

    public @Nullable PlayerHand attackingHand() {
        return this.attackingHand;
    }

    public float attackStrength() {
        return this.attackStrength;
    }

    /**
     * @see PlayerHand#swing
     */
    public void startAttack(final PlayerHand hand, final float strength) {
        this.pendingAttackHand = hand;
        this.attackStrength = strength;
    }

    public void endAttack() {
        this.attackCharge.stop();
        this.attackingHand = null;
    }

    /**
     * @see PlayerMixin#critical_combat$hookTick
     */
    public void tick(final CallbackInfo ci) {
        this.blockingState.tick();
        this.attackHeat.tick();
        this.attackCharge.tick();
        this.mainhand.tick();
        this.offhand.tick();

        this.combatWearCooldownTicks = Math.max(this.combatWearCooldownTicks - 1, 0);
        this.dualWieldFlipTicks = Math.max(this.dualWieldFlipTicks - 1, 0);

        // Drain blocking strength while holding block
        if (this.player.isBlocking()) {
            final @Nullable ItemStack blockingItem = this.blockingState.lastBlockItem;
            final boolean isBlade = blockingItem != null
                    && CCItem_.get(blockingItem.getItem()).canBlock();
            final float blockingTimerSeconds = isBlade
                    ? CCConfig.WEAPON_BLOCK_TIMER.get().floatValue()
                    : CCConfig.SHIELD_BLOCK_TIMER.get().floatValue();
            this.blockingState.blockingStrengthDrainPerTick = blockingTimerSeconds == 0f
                    ? 0f
                    : 1f / (blockingTimerSeconds * SharedConstants.TICKS_PER_SECOND);
        } else {
            this.blockingState.blockingStrengthDrainPerTick = 0f;
        }
    }

    /**
     * @see PlayerMixin#critical_combat$hookAttack
     */
    public void attack(final Entity target, final CallbackInfo ci) {
        if (this.player.isAutoSpinAttack())
            return;
        final PlayerHand attackingHand = this.pendingAttackHand;
        if (attackingHand == null) {
            ci.cancel();
            return;
        }
        this.attackingHand = attackingHand;
        this.pendingAttackHand = null;
        attackingHand.onAttack(target);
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
            if (CCConfig.HEAT_RESETS_ON_HURT.get()) {
                this.attackHeat.set(0f);
            }
        }
    }

    /**
     * @see MinecraftMixin#critical_combat$hookSwing
     */
    public boolean trySwing(final PlayerHand.Swing.Type swingType) {
        final boolean isDualWielding = this.isDualWielding();
        final Item mainhandItem = this.mainhand.getItemInHand().getItem();
        final Item offhandItem = this.offhand.getItemInHand().getItem();
        final @Nullable WeaponCapability mainhandWeapon = CCItem_.get(mainhandItem).asWeapon();
        final @Nullable WeaponCapability offhandWeapon = CCItem_.get(offhandItem).asWeapon();
        final boolean offhandFirst = isDualWielding
                && mainhandWeapon == offhandWeapon
                && this.dualWieldFlipTicks > 0;
        final PlayerHand tryFirst = offhandFirst
                ? this.offhand
                : this.mainhand;
        final PlayerHand trySecond = offhandFirst
                ? this.mainhand
                : this.offhand;
        InteractionHand swingHand = tryFirst.interactionHand;
        boolean success = tryFirst.trySwing(swingType);
        if (!success) {
            success = trySecond.trySwing(swingType);
            swingHand = trySecond.interactionHand;
        }
        if (!success)
            return false;
        if (isDualWielding) {
            this.dualWieldFlipTicks = swingHand == InteractionHand.OFF_HAND
                    ? 0
                    : Mth.ceil(this.mainhand.getCurrentItemAttackStrengthDelay()) + DUAL_WIELD_FLIP_WINDOW_TICKS;
        }
        return true;
    }

    public void setLastSwingHand(final InteractionHand hand) {
        this.lastSwingHand = hand;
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
        final @Nullable ItemStack blockingItem = this.blockingState.getLastBlockingItem();
        if (blockingItem == null)
            return;

        final CCItem_ ccitem = CCItem_.get(blockingItem.getItem());
        if (ccitem.canBlock()) {
            if (!this.player.level().isClientSide()) {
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

    public static record SynchedData(
            EntityDataAccessor<Float> attackHeat,
            EntityDataAccessor<Float> blockingStrength,
            EntityDataAccessor<Boolean> isCharging) {
    }
}
