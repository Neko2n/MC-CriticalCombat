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

import dev.nekotune.critical_combat.client.CriticalCombatClient;
import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import dev.nekotune.critical_combat.common.core.extension.player.PlayerHand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

@Mixin(value = Minecraft.class)
public abstract class MinecraftMixin {

    @Shadow
    protected abstract boolean startAttack();

    @Unique
    private boolean critical_combat$releasingChargeAttack = false;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void critical_combat$preventAttacksDuringCooldown(final CallbackInfoReturnable<Boolean> cir) {
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = Objects.requireNonNull(minecraft.player);
        final CCPlayer_ ccplayer = CCPlayer_.get(player);

        if (ccplayer.attackCharge.canCharge()) {
            if (!this.critical_combat$releasingChargeAttack)
                cir.setReturnValue(false);
            return;
        }

        if (!ccplayer.canSwing(PlayerHand.Swing.Type.ATTACK)) {
            cir.setReturnValue(false);
            return;
        }
    }

    @WrapOperation(method = "startAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V"))
    private void critical_combat$swingBeforeAttack(final MultiPlayerGameMode gameMode,
            final Player player, final Entity target, final Operation<Void> original) {
        if (CCPlayer_.get(player).trySwing(PlayerHand.Swing.Type.ATTACK))
            original.call(gameMode, player, target);
    }

    /**
     * Hook up {@link CCPlayer_#trySwing}
     */
    @WrapOperation(method = { "startAttack",
            "continueAttack" }, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;)V"))
    private void critical_combat$hookSwing(final LocalPlayer player, final InteractionHand hand,
            final Operation<Void> original) {
        final @Nullable HitResult target = Minecraft.getInstance().hitResult;
        if (target != null
                // Swings at entities are handled in swingBeforeAttack
                && target.getType() != HitResult.Type.ENTITY) {
            final var swingType = PlayerHand.Swing.Type.fromHitResult(target.getType());
            CCPlayer_.get(player).trySwing(swingType);
        }
        original.call(player, hand);
    }

    /**
     * Handle charging & releasing heavy attacks
     */
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void critical_combat$chargeHeavyAttack(final boolean isHeld, final CallbackInfo ci) {
        final Minecraft minecraft = Minecraft.getInstance();
        final LocalPlayer player = Objects.requireNonNull(minecraft.player);
        final CCPlayer_ ccplayer = CCPlayer_.get(player);
        final boolean isCharging = ccplayer.attackCharge.isCharging();
        if (!ccplayer.attackCharge.canCharge()) {
            if (isCharging)
                ccplayer.attackCharge.stop();
            return;
        }
        if (isHeld) {
            if (!isCharging && ccplayer.mainhand.isAttackRecovered())
                ccplayer.attackCharge.start();
            ci.cancel(); // Disable mining while charging up a heavy attack
        } else if (isCharging) {
            if (ccplayer.attackCharge.shouldSwing()) {
                this.critical_combat$releasingChargeAttack = true;
                this.startAttack();
                this.critical_combat$releasingChargeAttack = false;
            }
            ccplayer.attackCharge.stop();
        }
    }

    /**
     * Cancel charge attacks when opening GUI screens.
     */
    @Inject(method = "setScreen", at = @At("HEAD"))
    private void critical_combat$cancelChargeOnScreen(final @Nullable Screen screen, final CallbackInfo ci) {
        final @Nullable LocalPlayer player = Minecraft.getInstance().player;
        if (screen != null && player != null)
            CCPlayer_.get(player).attackCharge.stop();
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
                && CCConfig.WEAPON_BLOCK_PRIORITIZE_OFFHAND.get()
                && CCItem_.get(player.getMainHandItem().getItem()).canBlock()
                && !player.getOffhandItem().isEmpty()
                && !CCItem_.get(player.getOffhandItem().getItem()).canBlock()) {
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
