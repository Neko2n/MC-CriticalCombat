package dev.nekotune.critical_combat.mixin.minecraft.common;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.nekotune.critical_combat.common.core.extension.CCLivingEntity_;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

@Mixin(value = LivingEntity.class)
public abstract class LivingEntityMixin implements ClassExtensionMixin<CCLivingEntity_> {

    @Unique
    private final CCLivingEntity_ critical_combat$livingEntityExtension = new CCLivingEntity_(
            (LivingEntity) (Object) this);

    @Override
    public CCLivingEntity_ critical_combat$getExtension() {
        return this.critical_combat$livingEntityExtension;
    }

    // @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    // private void critical_combat$hookTick(final CallbackInfo ci) {
    //     this.critical_combat$livingEntityExtension.tick(ci);
    // }

    @Inject(method = "getKnockback", at = @At("RETURN"), cancellable = true)
    private void critical_combat$hookGetKnockback(final Entity attacker, final DamageSource damageSource,
            final CallbackInfoReturnable<Float> cir) {
        this.critical_combat$livingEntityExtension.getKnockback(attacker, damageSource, cir);
    }

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float critical_combat$modifyHurtAmount(final float amount, final DamageSource source) {
        return this.critical_combat$livingEntityExtension.modifyHurtAmount(amount, source);
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    private void critical_combat$hookHurt(final DamageSource source, final float amount,
            final CallbackInfoReturnable<Boolean> cir) {
        this.critical_combat$livingEntityExtension.hurt(source, amount, cir);
    }

    @Inject(method = "handleEntityEvent", at = @At("HEAD"), cancellable = true)
    private void critical_combat$hookHandleEntityEvent(final byte id, final CallbackInfo ci) {
        this.critical_combat$livingEntityExtension.handleEntityEvent(id, ci);
    }

    @ModifyConstant(method = "getCurrentSwingDuration", constant = @Constant(intValue = 6))
    private int critical_combat$hookGetCurrentSwingDuration(final int original) {
        return this.critical_combat$livingEntityExtension.getCurrentSwingDuration(original);
    }

    @ModifyConstant(method = "isBlocking", constant = @Constant(intValue = 5))
    private int critical_combat$modifyBlockingDelay(final int original) {
        return this.critical_combat$livingEntityExtension.modifyBlockingDelay(original);
    }

    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurtCurrentlyUsedShield(F)V", shift = At.Shift.AFTER))
    private void critical_combat$hookBlockedDamage(final DamageSource source, final float amount,
            final CallbackInfoReturnable<Boolean> cir) {
        this.critical_combat$livingEntityExtension.blockedDamage(source, amount);
    }

    // @Inject(method = "startUsingItem", at = @At(value = "HEAD"), cancellable = true)
    // private void critical_combat$hookStartUsingItem(final InteractionHand hand,
    //         final CallbackInfo ci) {
    //     this.critical_combat$livingEntityExtension.startUsingItem(hand, ci);
    // }
}
