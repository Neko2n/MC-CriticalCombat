package dev.nekotune.critical_combat.mixin.minecraft.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

@Mixin(value = AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    /**
     * Zoom in FOV while charging a heavy attack.
     */
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void critical_combat$zoomWhileChargingAttack(final CallbackInfoReturnable<Float> cir) {
        final AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        final CCPlayer_ ccplayer = CCPlayer_.get(player);
        final float attackCharge = ccplayer.attackCharge.get(0f);
        if (!ccplayer.attackCharge.isCharging())
            return;
        final float charge = Math.min(attackCharge, 1f);
        final float overflow = Math.max(1f, attackCharge) - 1f;
        final float modifierStrength = CCConfig.HEAVY_CHARGE_FOV_STRENGTH.get().floatValue();
        float zoom = 1f;
        zoom -= charge * charge * modifierStrength * 0.75f;
        zoom -= overflow * overflow * modifierStrength * 0.25f; 
        final float fovEffectScale = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
        cir.setReturnValue(cir.getReturnValue() * Mth.lerp(fovEffectScale, 1f, zoom));
    }
}