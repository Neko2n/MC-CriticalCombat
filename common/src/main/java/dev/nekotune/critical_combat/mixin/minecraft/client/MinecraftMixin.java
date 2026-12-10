package dev.nekotune.critical_combat.mixin.minecraft.client;

import java.util.Objects;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.nekotune.critical_combat.client.CriticalCombatClient;
import dev.nekotune.critical_combat.shared.extensions.CCPlayer_;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.HitResult;

@Mixin(value = Minecraft.class)
public abstract class MinecraftMixin {

    @Shadow
    private boolean startAttack() {
        throw new AssertionError();
    }

    @Unique
    private boolean critical_combat$releasingChargeAttack = false;

    /**
     * Prevent attacking while on cooldown.
     */
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void critical_combat$preventAttacksDuringCooldown(final CallbackInfoReturnable<Boolean> cir) {
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = Objects.requireNonNull(minecraft.player);
        final CCPlayer_ ccplayer = CCPlayer_.get(player);

        // Cannot attack while charging up a heavy attack
        if (ccplayer.chargeTracker.canCharge()) {
            if (!this.critical_combat$releasingChargeAttack)
                cir.setReturnValue(false);
            return;
        }

        // Cannot attack while your attack is on cooldown
        if (!ccplayer.canAttack()) {
            cir.setReturnValue(false);
            return;
        }
    }

    /**
     * Hook up {@link CCPlayer_#swing}
     */
    @Inject(method = "startAttack", at = @At("RETURN"))
    private void critical_combat$hookSwing(final CallbackInfoReturnable<Boolean> cir) {
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = Objects.requireNonNull(minecraft.player);
        final CCPlayer_ ccplayer = CCPlayer_.get(player);
        final boolean isMining = minecraft.hitResult != null
                && minecraft.hitResult.getType() == HitResult.Type.BLOCK;
        ccplayer.swing(isMining, cir);
    }

    /**
     * Handle charging & releasing heavy attacks
     */
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void critical_combat$chargeHeavyAttack(final boolean isHeld, final CallbackInfo ci) {
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = Objects.requireNonNull(minecraft.player);
        final CCPlayer_ ccplayer = CCPlayer_.get(player);
        final boolean isCharging = ccplayer.chargeTracker.isCharging();
        if (!ccplayer.chargeTracker.canCharge()) {
            if (isCharging)
                ccplayer.chargeTracker.stopCharging();
            return;
        }
        if (isHeld) {
            if (!isCharging && ccplayer.canAttack())
                ccplayer.chargeTracker.startCharging();
            ci.cancel(); // Disable mining while charging up a heavy attack
        } else if (isCharging) {
            if (ccplayer.chargeTracker.shouldSwing()) {
                this.critical_combat$releasingChargeAttack = true;
                this.startAttack();
                this.critical_combat$releasingChargeAttack = false;
            }
            ccplayer.chargeTracker.stopCharging();
        }
    }

    /**
     * Cancel charge attacks when opening GUI screens.
     */
    @Inject(method = "setScreen", at = @At("HEAD"))
    private void critical_combat$cancelChargeOnScreen(final @Nullable Screen screen, final CallbackInfo ci) {
        final @Nullable LocalPlayer player = Minecraft.getInstance().player;
        if (screen != null && player != null)
            CCPlayer_.get(player).chargeTracker.stopCharging();
    }

    /**
     * Hook up client-sided ticking logic.
     */
    @Inject(method = "tick", at = @At("TAIL"))
    private void critical_combat$tickClient(final CallbackInfo ci) {
        CriticalCombatClient.tick((Minecraft) (Object) this);
    }
}
