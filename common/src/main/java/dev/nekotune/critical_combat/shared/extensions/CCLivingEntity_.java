package dev.nekotune.critical_combat.shared.extensions;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.nekotune.critical_combat.CCConfig;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.mixin.minecraft.shared.LivingEntityMixin;
import dev.nekotune.critical_combat.shared.content.AttackType;
import dev.nekotune.critical_combat.shared.definition.WeaponCapability;
import dev.nekotune.critical_combat.shared.content.registry.CCSoundEvents;
import net.minecraft.SharedConstants;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;

/**
 * Extended logic appended to LivingEntity entities.
 *
 * @see LivingEntityMixin
 */
@ParametersAreNonnullByDefault
public final class CCLivingEntity_ {

    /**
     * Returns the extension associated with the given entity.
     *
     * @param entity The entity to get the extension for
     * @return CCLivingEntity extension for the given entity
     */
    @SuppressWarnings("unchecked")
    public static CCLivingEntity_ get(final LivingEntity entity) {
        return ((ClassExtensionMixin<CCLivingEntity_>) entity).critical_combat$getExtension();
    }

    public final LivingEntity entity;

    public CCLivingEntity_(final LivingEntity entity) {
        this.entity = entity;
    }

    // /** @see LivingEntityMixin#critical_combat$hookTick */
    // public void tick(final CallbackInfo ci) {
    // if (this.entity.isUsingItem()
    // && this.entity.getUsedItemHand() == InteractionHand.OFF_HAND
    // && this.entity instanceof final Player player
    // && !CCPlayer_.get(player).isOffhandEnabled()) {
    // this.entity.stopUsingItem();
    // }
    // }

    /**
     * @see LivingEntityMixin#critical_combat$hookGetKnockback
     */
    public void getKnockback(final Entity target, final DamageSource damageSource,
            final CallbackInfoReturnable<Float> cir) {
        final Entity attacker = damageSource.getEntity();
        if (attacker instanceof final Player player) {
            final CCItem_ ccitem = CCItem_.get(player.getWeaponItem().getItem());
            final @Nullable WeaponCapability heldWeapon = ccitem.getWeaponCapability();
            if (heldWeapon == null)
                return;
            final CCPlayer_ ccplayer = CCPlayer_.get(player);

            // Scale the knockback of LIGHT-type weapons with the player's heat
            if (heldWeapon.attackType() == AttackType.SPAM) {
                final float maxKbModifier = heldWeapon.attackType().shouldCrit(player, this.entity) ? 1.5f : 1f;
                final float kbModifier = Mth.map(ccplayer.getAttackHeat(), 0f, 1f, 0.5f, maxKbModifier);
                cir.setReturnValue(cir.getReturnValue() * kbModifier);
                return;
            }

            // Scale the knockback of HEAVY-type weapons with your attack charge
            if (heldWeapon.attackType() == AttackType.CHARGE) {
                final float attackCharge = ccplayer.chargeTracker.getAttackCharge();
                final float maxKbModifier = CCConfig.HEAVY_KNOCKBACK_SCALE.get().floatValue();
                float kbModifier = Mth.map(Math.max(1f, attackCharge), 1f, 2f, 1f, maxKbModifier);
                kbModifier *= heldWeapon.attackType().shouldCrit(player, target) ? 2f : 1f;
                cir.setReturnValue(cir.getReturnValue() * kbModifier);
                return;
            }
        }
    }

    /**
     * @see LivingEntityMixin#critical_combat$modifyHurtAmount
     */
    public float modifyHurtAmount(final float amount, final DamageSource source) {

        // Scale the damage of LIGHT-type weapons with the player's heat
        if (source.getEntity() instanceof final Player player) {
            final @Nullable ItemStack weaponItem = source.getWeaponItem();
            if (weaponItem != null) {
                final CCItem_ ccitem = CCItem_.get(weaponItem.getItem());
                if (ccitem.isAttackType(AttackType.SPAM)) {
                    final CCPlayer_ ccplayer = CCPlayer_.get(player);
                    final float minDmgScale = CCConfig.HEAT_DAMAGE_SCALE.get().floatValue();
                    return amount * Mth.map(ccplayer.getAttackHeat(), 0f, 1f, minDmgScale, 1f);
                }
            }
        }
        return amount;
    }

    /**
     * @see LivingEntityMixin#critical_combat$hookHurt
     */
    public void hurt(final DamageSource source, final float amount,
            final CallbackInfoReturnable<Boolean> cir) {

        // Modify how immunity frames work on LIGHT-type weapons
        if (cir.getReturnValue() && this.entity.invulnerableTime == 20) {
            final @Nullable ItemStack usedWeaponItem = source.getWeaponItem();
            if (usedWeaponItem != null) {
                final CCItem_ ccitem = CCItem_.get(usedWeaponItem.getItem());
                if (ccitem.isAttackType(AttackType.SPAM)) {
                    final double attackSpeed;
                    if (source.getEntity() instanceof final LivingEntity attacker) {
                        attackSpeed = Math.max(2D, attacker.getAttributeValue(Attributes.ATTACK_SPEED));
                    } else {
                        attackSpeed = 4D;
                    }
                    final long iframes = Math.round(Mth.map(attackSpeed, 2D, 4D, 5D, 1D));
                    this.entity.invulnerableTime = 10 + (int) iframes;
                }
            }
        }
    }

    /**
     * @see LivingEntityMixin#critical_combat$hookHandleEntityEvent
     */
    public void handleEntityEvent(final byte id, final CallbackInfo ci) {
        ItemStack stack = this.entity.getUseItem();
        if (stack.isEmpty())
            stack = this.entity.getMainHandItem();
        final CCItem_ ccitem = CCItem_.get(stack.getItem());
        switch (id) {
            case EntityEvent.ATTACK_BLOCKED:

                // Blocking with a blade plays a unique sound
                if (ccitem.canBlock()) {
                    this.entity.playSound(CCSoundEvents.BLADE_BLOCK.get(), 0.5f,
                            0.8f + this.entity.level().getRandom().nextFloat() * 0.4f);

                    ci.cancel();
                }
                break;
            case EntityEvent.SHIELD_DISABLED:

                // Blades play unique sounds when their block is disabled
                if (ccitem.canBlock()) {
                    this.entity.playSound(SoundEvents.ITEM_BREAK, 0.8f,
                            0.8f + this.entity.level().getRandom().nextFloat() * 0.4f);
                    ci.cancel();
                }
                break;
        }
    }

    /**
     * @see LivingEntityMixin#critical_combat$hookGetCurrentSwingDuration
     */
    public int getCurrentSwingDuration(final int original) {
        final ItemStack stack = this.entity.getMainHandItem();

        // Scale the swing duration (animation) of specific weapons with
        // their attack speed
        if (this.entity instanceof final Player player) {
            final int scaled = Math.max(1, Math.round(player.getCurrentItemAttackStrengthDelay()));
            final @Nullable WeaponCapability heldWeapon = CCItem_.get(stack.getItem())
                    .getWeaponCapability();
            if (heldWeapon != null && heldWeapon.pose().isDurationScaled) {
                return scaled;
            }
        }
        return original;
    }

    /**
     * @see LivingEntityMixin#critical_combat$hookGetBlockingDelay
     */
    public int modifyBlockingDelay(final int original) {
        return 0;
    }

    /**
     * Only runs on the server-side due to how {@link LivingEntity#hurt} works
     * 
     * @see LivingEntityMixin#critical_combat$hookBlockedDamage
     */
    public void blockedDamage(final DamageSource source, final float amount) {
        final ItemStack blockingItem = this.entity.getUseItem();
        if (blockingItem.isEmpty())
            return;
        boolean isWeak = false;
        if (this.entity instanceof final Player player) {
            final CCPlayer_ ccplayer = CCPlayer_.get(player);
            isWeak = ccplayer.blockingTracker.isWeak();
        }
        final boolean disableBlock = this.shouldDisableBlock(source, amount);
        if (isWeak || disableBlock) {
            this.entity.stopUsingItem();
            final double cdSeconds = disableBlock
                    ? CCConfig.BLOCK_COOLDOWN_BROKEN.get()
                    : CCConfig.BLOCK_COOLDOWN_WEAK.get();
            final int cdTicks = Mth.ceil(cdSeconds * SharedConstants.TICKS_PER_SECOND);
            if (this.entity instanceof final Player player) {
                player.getCooldowns().addCooldown(blockingItem.getItem(), cdTicks);
            }
            if (disableBlock)
                this.entity.level().broadcastEntityEvent(this.entity, (byte) 30);
            this.entity.hurt(source, amount);
        } else {
            if (this.entity instanceof final Player player) {
                final CCPlayer_ ccplayer = CCPlayer_.get(player);

                // Apply the damage to your block strength
                final CCItem_ ccitem = CCItem_.get(blockingItem.getItem());
                final float damageMod = ccitem.canBlock()
                        ? 0.1f
                        : 0.05f;
                final float bs = ccplayer.blockingTracker.getBlockingStrength() - (amount * damageMod);
                if (!player.level().isClientSide)
                    player.getEntityData().set(ccplayer.synchedData.blockingStrength(),
                            Mth.clamp(bs, 0f, 1f));
            }
        }
    }

    private boolean shouldDisableBlock(final DamageSource source, final float amount) {
        final ItemStack blockingItem = this.entity.getUseItem();

        // Explosions disable blocking for blades
        final CCItem_ ccitem = CCItem_.get(blockingItem.getItem());
        if (source.is(DamageTypeTags.IS_EXPLOSION)
                && ccitem.canBlock()
                && !CCConfig.WEAPONS_BLOCK_EXPLOSIONS.get())
            return true;

        if (source.getDirectEntity() instanceof final LivingEntity attacker) {
            final ItemStack weapon = attacker.getWeaponItem();

            // Axes disable blocking
            if (weapon.getItem() instanceof AxeItem
                    && CCConfig.AXES_DISABLE_BLOCKING.get())
                return true;

            // Heavy weapons disable blocking
            if (CCItem_.get(weapon.getItem()).isAttackType(AttackType.CHARGE)) {
                if (attacker instanceof final Player player) {
                    if (CCConfig.HEAVY_ALWAYS_DISABLES_BLOCK.get()
                            || AttackType.CHARGE.shouldCrit(player, attacker))
                        return true;
                } else {
                    return true;
                }
            }
        }

        return false;
    }

    // /** @see LivingEntityMixin#critical_combat$hookStartUsingItem */
    // public void startUsingItem(final InteractionHand hand, final CallbackInfo ci)
    // {
    // if (hand == InteractionHand.OFF_HAND
    // && this.entity instanceof final Player player) {
    // final CCPlayer_ ccplayer = CCPlayer_.get(player);
    // if (!ccplayer.isOffhandEnabled())
    // ci.cancel();
    // }
    // }
}
