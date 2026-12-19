package dev.nekotune.critical_combat.mixin.minecraft.common;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.nekotune.critical_combat.common.core.extension.CCItemStack_;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import dev.nekotune.critical_combat.common.core.extension.player.PlayerHand;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

@Mixin(value = ItemStack.class)
public abstract class ItemStackMixin implements ClassExtensionMixin<CCItemStack_> {

    @Unique
    private final CCItemStack_ critical_combat$itemStackExtension = new CCItemStack_((ItemStack) (Object) this);

    @Override
    public CCItemStack_ critical_combat$getExtension() {
        return this.critical_combat$itemStackExtension;
    }

    @Unique
    private @Nullable Player critical_combat$postHurtAttacker = null;

    @Inject(method = "postHurtEnemy", at = @At("HEAD"))
    private void critical_combat$markAttackerForCombatWearCooldown(final LivingEntity target,
            final Player attacker, final CallbackInfo ci) {
        critical_combat$postHurtAttacker = attacker;
    }

    @Inject(method = "postHurtEnemy", at = @At("TAIL"))
    private void critical_combat$setCombatWearCooldown(final LivingEntity target,
            final Player attacker, final CallbackInfo ci) {
        critical_combat$postHurtAttacker = null;
    }

    @Inject(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("HEAD"), cancellable = true)
    private void critical_combat$hookHurtAndBreak(final int damage, final LivingEntity entity,
            final EquipmentSlot slot, final CallbackInfo ci) {
        this.critical_combat$itemStackExtension.hurtAndBreak(damage, entity, slot,
                this.critical_combat$postHurtAttacker, ci);
    }

    // It's typical to hardcode EquipmentSlot.MAINHAND in calls to hurtAndBreak
    @ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("HEAD"), argsOnly = true)
    private EquipmentSlot critical_combat$useAttackingHandSlot(final EquipmentSlot slot) {
        final @Nullable Player attacker = this.critical_combat$postHurtAttacker;
        if (attacker == null)
            return slot;
        final @Nullable PlayerHand hand = CCPlayer_.get(attacker).attackingHand();
        return hand == null ? slot : LivingEntity.getSlotForHand(hand.interactionHand);
    }
}
