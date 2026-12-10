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

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.nekotune.critical_combat.CCConfig;
import dev.nekotune.critical_combat.client.CriticalCombatClient;
import dev.nekotune.critical_combat.shared.WeaponType;
import dev.nekotune.critical_combat.shared.extensions.CCPlayer_;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

@Mixin(value = Minecraft.class)
public abstract class MinecraftMixin {

    @Shadow
    protected abstract boolean startAttack();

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

    /**
     * Delays using the mainhand until after the offhand has been tried.
     */
    @Unique
    private boolean critical_combat$delayedMainhandUse = false;

    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void critical_combat$resetDelayedMainhandUse(final CallbackInfo ci) {
        this.critical_combat$delayedMainhandUse = false;
    }

    /**
     * Prioritize using the offhand over blocking with blades.
     */
    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult critical_combat$delayBladeUse(final MultiPlayerGameMode gameMode,
            final Player player, final InteractionHand hand,
            final Operation<InteractionResult> original) {
        if (hand == InteractionHand.MAIN_HAND
                && CCConfig.BLADE_BLOCK_ENABLED.get()
                && CCConfig.BLADE_BLOCK_PRIORITIZE_OFFHAND.get()
                && WeaponType.BLADE.contains(player.getMainHandItem().getItem())
                && !player.getOffhandItem().isEmpty()
                && !WeaponType.BLADE.contains(player.getOffhandItem().getItem())) {
            this.critical_combat$delayedMainhandUse = true;
            return InteractionResult.PASS;
        }
        return original.call(gameMode, player, hand);
    }

    @Unique
    private void critical_combat$useDelayedMainhand() {
        if (!this.critical_combat$delayedMainhandUse)
            return;
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = Objects.requireNonNull(minecraft.player);
        final InteractionResult result = Objects.requireNonNull(minecraft.gameMode)
                .useItem(player, InteractionHand.MAIN_HAND);
        if (result.consumesAction()) {
            if (result.shouldSwing())
                player.swing(InteractionHand.MAIN_HAND);
            minecraft.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
        }
    }

    /**
     * Failed offhand actions don't block the mainhand.
     */
    @WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult critical_combat$ignoreFailedOffhandPlacement(final MultiPlayerGameMode gameMode,
            final LocalPlayer player, final InteractionHand hand, final BlockHitResult hitResult,
            final Operation<InteractionResult> original) {
        final InteractionResult result = original.call(gameMode, player, hand, hitResult);
        if (hand == InteractionHand.OFF_HAND
                && this.critical_combat$delayedMainhandUse
                && result == InteractionResult.FAIL)
            this.critical_combat$useDelayedMainhand();
        return result;
    }
    
    /**
     * Use the delayed mainhand if nothing was used in the offhand.
     */
    @Inject(method = "startUseItem", at = @At("TAIL"))
    private void critical_combat$hookUseDelayedMainhand(final CallbackInfo ci) {
        this.critical_combat$useDelayedMainhand();
    }
}
