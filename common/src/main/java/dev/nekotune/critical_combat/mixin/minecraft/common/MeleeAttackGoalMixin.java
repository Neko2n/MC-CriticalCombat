package dev.nekotune.critical_combat.mixin.minecraft.common;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.nekotune.critical_combat.common.core.content.AttackType;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * Modifies how mobs attack depending on the type of weapon they're holding.
 */
@Mixin(MeleeAttackGoal.class)
public abstract class MeleeAttackGoalMixin {

    private static final float LIGHT_WEAPON_COOLDOWN_DIVISOR = 2f;

    @Shadow
    @Final
    protected PathfinderMob mob;
    @Shadow
    private int ticksUntilNextAttack;

    /**
     * Make mobs attack twice as fast when they're using a LIGHT-type weapon.
     * 
     * @see MeleeAttackGoalMixin#critical_combat$fasterLightWeaponAttacks(CallbackInfoReturnable)
     */
    @Inject(method = "resetAttackCooldown", at = @At("TAIL"))
    private void critical_combat$fasterLightWeaponAttacks(final CallbackInfo ci) {
        if (CCItem_.get(this.mob.getWeaponItem().getItem())
                .isAttackType(AttackType.SPAM)) {
            this.ticksUntilNextAttack /= LIGHT_WEAPON_COOLDOWN_DIVISOR;
        }
    }

    /**
     * Make mobs attack twice as fast when they're using a LIGHT-type weapon.
     * 
     * @see MeleeAttackGoalMixin#critical_combat$fasterLightWeaponAttacks(CallbackInfo)
     */
    @Inject(method = "getAttackInterval", at = @At("RETURN"))
    private void critical_combat$fasterLightWeaponAttacks(final CallbackInfoReturnable<Integer> cir) {
        if (CCItem_.get(this.mob.getWeaponItem().getItem())
                .isAttackType(AttackType.SPAM)) {
            cir.setReturnValue(Math.round(cir.getReturnValue() / LIGHT_WEAPON_COOLDOWN_DIVISOR));
        }
    }
}
