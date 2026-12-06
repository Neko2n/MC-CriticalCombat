package dev.nekotune.critical_combat.mixin.minecraft.client;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;

import dev.nekotune.critical_combat.client.model.CCItemInHandRenderer_;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.shared.extensions.CCPlayer_;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

@Mixin(value = ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin implements ClassExtensionMixin<CCItemInHandRenderer_> {

    @Unique
    private CCItemInHandRenderer_ critical_combat$itemInHandRendererExtension;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Override
    public CCItemInHandRenderer_ critical_combat$getExtension() {
        return this.critical_combat$itemInHandRendererExtension;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void critical_combat$initItemInHandRendererExtension(final Minecraft minecraft,
            final EntityRenderDispatcher entityRenderDispatcher, final ItemRenderer itemRenderer,
            final CallbackInfo ci) {
        final ItemInHandRenderer itemInHandRenderer = (ItemInHandRenderer) (Object) this;
        this.critical_combat$itemInHandRendererExtension = new CCItemInHandRenderer_(
                itemInHandRenderer, minecraft, entityRenderDispatcher, itemRenderer);
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void critical_combat$hookRenderArmWithItem(
            final AbstractClientPlayer player,
            final float partialTicks,
            final float pitch,
            final InteractionHand hand,
            final float swingProgress,
            final ItemStack stack,
            final float equippedProgress,
            final PoseStack poseStack,
            final MultiBufferSource buffer,
            final int combinedLight,
            final CallbackInfo ci) {
        this.critical_combat$itemInHandRendererExtension
                .renderArmWithItem(player, partialTicks, pitch, hand, swingProgress,
                        stack, equippedProgress, poseStack, buffer, combinedLight, ci);
    }

    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V", shift = At.Shift.AFTER), slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getUseAnimation()Lnet/minecraft/world/item/UseAnim;"), to = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;isAutoSpinAttack()Z")), require = 1)
    private void critical_combat$hookApplyUseAnimationTransform(
            final AbstractClientPlayer player,
            final float partialTicks,
            final float pitch,
            final InteractionHand hand,
            final float swingProgress,
            final ItemStack stack,
            final float equippedProgress,
            final PoseStack poseStack,
            final MultiBufferSource buffer,
            final int combinedLight,
            final CallbackInfo ci) {
        final HumanoidArm arm = hand == InteractionHand.MAIN_HAND
                ? player.getMainArm()
                : player.getMainArm().getOpposite();
        this.critical_combat$itemInHandRendererExtension
                .applyUseAnimationTransform(poseStack, stack, player, arm, partialTicks);
    }

    /**
     * Only play the equip animation when you're actually equipping the item.
     */
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"))
    private float critical_combat$onlyCooldownOnEquip(final float original) {
        final LocalPlayer localPlayer = this.minecraft.player;
        if (localPlayer != null) {
            final CCPlayer_ ccplayer = CCPlayer_.get(localPlayer);
            return ccplayer.handTrackers.get(InteractionHand.MAIN_HAND).getEquipProgress(1f);
        }
        return original;
    }
}
