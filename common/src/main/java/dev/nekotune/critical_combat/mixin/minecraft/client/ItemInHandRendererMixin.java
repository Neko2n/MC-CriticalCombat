package dev.nekotune.critical_combat.mixin.minecraft.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;

import dev.nekotune.critical_combat.client.model.CCItemInHandRenderer_;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

@Mixin(value = ItemInHandRenderer.class)
public class ItemInHandRendererMixin implements ClassExtensionMixin<CCItemInHandRenderer_> {

    @Unique
    private CCItemInHandRenderer_ critical_combat$itemInHandRendererExtension;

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

    /**
     * Backported fix from 1.21.11 stopping comparisons from failing when
     * an item loses durability.
     * (fixes the re-equip animation playing when an item takes damage)
     */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;matches(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean critical_combat$ignoreDamageForSwap(final ItemStack a, final ItemStack b,
            final Operation<Boolean> original) {
        if (original.call(a, b))
            return true;
        if (!ItemStack.isSameItem(a, b))
            return false;
        final ItemStack a2 = a.copy(), b2 = b.copy();
        a2.remove(DataComponents.DAMAGE);
        b2.remove(DataComponents.DAMAGE);
        return ItemStack.matches(a2, b2);
    }
}
