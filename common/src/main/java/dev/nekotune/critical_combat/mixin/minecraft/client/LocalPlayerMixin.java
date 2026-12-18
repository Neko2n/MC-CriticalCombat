package dev.nekotune.critical_combat.mixin.minecraft.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import net.minecraft.client.player.LocalPlayer;

@Mixin(value = LocalPlayer.class)
public abstract class LocalPlayerMixin {

    @Shadow
    protected int sprintTriggerTime;

    /**
     * Slow the player down while charging a heavy attack.
     */
    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/Input;tick(ZF)V", shift = At.Shift.AFTER))
    private void critical_combat$slowWhileChargingAttack(final CallbackInfo ci) {
        final LocalPlayer player = (LocalPlayer) (Object) this;
        final CCPlayer_ ccplayer = CCPlayer_.get(player);
        if (ccplayer.attackCharge.isCharging() && !player.isPassenger()) {
            final float speed = CCConfig.HEAVY_CHARGE_SLOWDOWN.get().floatValue();
            player.input.leftImpulse *= speed;
            player.input.forwardImpulse *= speed;
            if (!CCConfig.HEAVY_CHARGE_SPRINT.get()) {
                this.sprintTriggerTime = 0;
            }
        }
    }
}