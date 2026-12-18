package dev.nekotune.critical_combat.mixin.minecraft.common;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.core.content.AttackType;
import dev.nekotune.critical_combat.common.core.definition.WeaponCapability;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import dev.nekotune.critical_combat.common.core.extension.player.PlayerHand;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_.SynchedData;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@Mixin(value = Player.class)
public abstract class PlayerMixin implements ClassExtensionMixin<CCPlayer_> {

    @Unique
    private static final SynchedData critical_combat$synchedData = new SynchedData(
            SynchedEntityData.defineId(Player.class, EntityDataSerializers.FLOAT),
            SynchedEntityData.defineId(Player.class, EntityDataSerializers.FLOAT),
            SynchedEntityData.defineId(Player.class, EntityDataSerializers.BOOLEAN));

    @Unique
    private final CCPlayer_ critical_combat$playerExtension = new CCPlayer_((Player) (Object) this,
            critical_combat$synchedData);

    @Override
    public CCPlayer_ critical_combat$getExtension() {
        return this.critical_combat$playerExtension;
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void critical_combat$hookDefineSynchedData(final SynchedEntityData.Builder builder, final CallbackInfo ci) {
        CCPlayer_.defineSynchedData(builder, critical_combat$synchedData);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void critical_combat$hookTick(final CallbackInfo ci) {
        this.critical_combat$playerExtension.tick(ci);
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    public void critical_combat$hookAttack(final Entity target, final CallbackInfo ci) {
        this.critical_combat$playerExtension.attack(target, ci);
    }

    @Inject(method = "hurt", at = @At("RETURN"), cancellable = true)
    private void critical_combat$hookHurt(final DamageSource source, final float amount,
            final CallbackInfoReturnable<Boolean> cir) {
        this.critical_combat$playerExtension.hurt(source, amount, cir);
    }

    @Inject(method = "getWeaponItem", at = @At("HEAD"), cancellable = true)
    private void critical_combat$overrideWeaponItem(final CallbackInfoReturnable<ItemStack> cir) {
        final PlayerHand attackingHand = this.critical_combat$playerExtension.attackingHand();
        if (attackingHand != null)
            cir.setReturnValue(attackingHand.getItemInHand());
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double critical_combat$useHandAttributes(final Player player,
            final Holder<Attribute> attribute, final Operation<Double> original) {
        final @Nullable PlayerHand hand = this.critical_combat$playerExtension.attackingHand();
        return hand != null
                ? hand.getAttributeValue(attribute)
                : original.call(player, attribute);
    }

    @Inject(method = "getCurrentItemAttackStrengthDelay", at = @At("HEAD"), cancellable = true)
    public void critical_combat$removeAttackCDForLightWeapons(final CallbackInfoReturnable<Float> cir) {
        final Player player = (Player) (Object) this;
        if (player.isHolding(stack -> CCItem_.get(stack.getItem()).isAttackType(AttackType.SPAM))) {
            cir.setReturnValue(Float.MIN_NORMAL);
        }
    }

    @ModifyVariable(method = "attack", ordinal = 2, at = @At(value = "STORE", ordinal = 0))
    private boolean critical_combat$changeCritCriteria(final boolean defaultCriteria, final Entity target) {
        final Player player = (Player) (Object) this;
        final CCItem_ ccitem = CCItem_.get(player.getWeaponItem().getItem());
        final @Nullable WeaponCapability heldWeapon = ccitem.asWeapon();
        if (heldWeapon == null)
            return false; // Non-weapons can no longer crit
        return heldWeapon.attackType().shouldCrit(player, target);
    }

    @ModifyConstant(method = "disableShield", constant = @Constant(intValue = 100))
    private int critical_combat$changeShieldDisableCooldown(final int original) {
        return Mth.ceil(CCConfig.BLOCK_COOLDOWN_BROKEN.get() * SharedConstants.TICKS_PER_SECOND);
    }

    @Inject(method = "hurtCurrentlyUsedShield", at = @At(value = "HEAD"), cancellable = true)
    private void critical_combat$hookHurtCurrentlyUsedShield(final float damageAmount,
            final CallbackInfo ci) {
        this.critical_combat$playerExtension.hurtCurrentlyUsedShield(damageAmount, ci);
    }

    @Inject(method = "getItemBySlot", at = @At("HEAD"), cancellable = true)
    private void critical_combat$hookGetItemBySlot(final EquipmentSlot slot,
            final CallbackInfoReturnable<ItemStack> cir) {
        this.critical_combat$playerExtension.getItemBySlot(slot, cir);
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getAttackStrengthScale(F)F"))
    private float critical_combat$overrideAttackStrength(final float original) {
        return this.critical_combat$playerExtension.attackCharge.canCharge()
                ? 1f
                : this.critical_combat$playerExtension.attackingHand() != null
                        ? this.critical_combat$playerExtension.attackStrength()
                        : original;
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void critical_combat$endAttack(final Entity target,
            final CallbackInfo ci) {
        this.critical_combat$playerExtension.endAttack();
    }
}
