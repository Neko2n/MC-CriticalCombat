package dev.nekotune.critical_combat.client.model;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.nekotune.critical_combat.client.model.poses.FirstPersonChargePoses;
import dev.nekotune.critical_combat.client.model.poses.FirstPersonChargePoses.FirstPersonChargePose;
import dev.nekotune.critical_combat.client.model.poses.FirstPersonSwingPoses;
import dev.nekotune.critical_combat.client.model.poses.FirstPersonSwingPoses.FirstPersonSwingPose;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.mixin.minecraft.client.ItemInHandRendererMixin;
import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.common.core.content.AttackType;
import dev.nekotune.critical_combat.common.core.definition.WeaponCapability;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import dev.nekotune.critical_combat.common.core.extension.player.PlayerHand;
import dev.nekotune.critical_combat.common.core.content.registry.tags.CCItemTags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Extends the functionality of the ItemInHandRenderer for
 * {@link CriticalCombat}
 * 
 * @see ItemInHandRendererMixin
 */
@ParametersAreNonnullByDefault
public final class CCItemInHandRenderer_ {

    /**
     * Returns the extension associated with the given ItemInHandRenderer.
     * 
     * @param renderer The ItemInHandRenderer to get the extension for
     * @return CCItemInHandRenderer extension for the given renderer
     */
    @SuppressWarnings("unchecked")
    public static CCItemInHandRenderer_ get(final ItemInHandRenderer renderer) {
        return ((ClassExtensionMixin<CCItemInHandRenderer_>) renderer).critical_combat$getExtension();
    }

    public final ItemInHandRenderer itemInHandRenderer;
    public final Minecraft minecraft;
    public final EntityRenderDispatcher entityRenderDispatcher;
    public final ItemRenderer itemRenderer;
    private float weakBlockTicks = 0f;

    /**
     * @see ItemInHandRendererMixin#critical_combat$initItemInHandRendererExtension
     */
    public CCItemInHandRenderer_(final ItemInHandRenderer itemInHandRenderer,
            final Minecraft minecraft, final EntityRenderDispatcher entityRenderDispatcher,
            final ItemRenderer itemRenderer) {
        this.itemInHandRenderer = itemInHandRenderer;
        this.minecraft = minecraft;
        this.entityRenderDispatcher = entityRenderDispatcher;
        this.itemRenderer = itemRenderer;
    }

    /**
     * @see ItemInHandRendererMixin#critical_combat$hookRenderArmWithItem
     */
    public final void renderArmWithItem(
            final AbstractClientPlayer player,
            final float partialTicks,
            final float pitch,
            final InteractionHand hand,
            final ItemStack stack,
            final float equippedProgress,
            final PoseStack poseStack,
            final MultiBufferSource buffer,
            final int combinedLight,
            final CallbackInfo ci) {

        // Disable arm rendering when the arm is disabled
        final CCPlayer_ ccplayer = CCPlayer_.get(player);
        if (hand == InteractionHand.OFF_HAND && !ccplayer.isOffhandEnabled()) {
            ci.cancel();
            return;
        }

        if (player.isScoping() || player.isAutoSpinAttack())
            return;

        // Only apply the custom renderer to weapons
        final CCItem_ ccitem = CCItem_.get(stack.getItem());
        final @Nullable WeaponCapability weapon = ccitem.asWeapon();
        if (weapon == null)
            return;

        if (player.isUsingItem() && player.getUseItemRemainingTicks() > 0
                && player.getUsedItemHand() == hand)
            return;

        final boolean isMainhand = hand == InteractionHand.MAIN_HAND;

        final HumanoidArm arm = isMainhand
                ? player.getMainArm()
                : player.getMainArm().getOpposite();
        final PlayerHand playerHand = isMainhand
                ? ccplayer.mainhand
                : ccplayer.offhand;

        poseStack.pushPose();
        poseStack.mulPose(this.getItemArmTransform(stack, arm));
        poseStack.mulPose(this.getItemArmEquipTransform(stack, arm, equippedProgress));

        Matrix4f actionTransform = new Matrix4f();

        float attackRecovery = playerHand.getAttackRecovery(partialTicks);
        attackRecovery *= attackRecovery * attackRecovery;
        final @Nullable PlayerHand.Swing swing = playerHand.getActiveSwing();
        if (swing != null) {
            final float swingProgress = swing.getAnimationProgress(partialTicks);
            actionTransform = this.getItemArmSwingTransform(stack, arm, swingProgress, partialTicks);
            attackRecovery = Mth.map(swingProgress, 0f, 1f, 1f, attackRecovery);
        } else if (ccplayer.attackCharge.canCharge()) {
            final float charge = ccplayer.attackCharge.get(partialTicks);
            actionTransform = getItemArmChargeTransform(stack, arm, charge, partialTicks);
        }

        attackRecovery = Mth.map(equippedProgress, 0f, 1f, attackRecovery, 1f);
        poseStack.mulPose(this.getItemArmRecoverTransform(stack, arm, attackRecovery));
        poseStack.mulPose(actionTransform);

        final boolean isRightArm = arm == HumanoidArm.RIGHT;
        final ItemDisplayContext displayContext = isRightArm
                ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        this.itemInHandRenderer.renderItem(player, stack, displayContext, !isRightArm,
                poseStack, buffer, combinedLight);
        poseStack.popPose();
        ci.cancel(); // Override vanilla rendering
    }

    /**
     * @see ItemInHandRendererMixin#critical_combat$hookApplyUseAnimationTransform
     */
    public void applyUseAnimationTransform(final PoseStack poseStack,
            final ItemStack stack, final AbstractClientPlayer player,
            final HumanoidArm arm, final float partialTicks) {
        poseStack.mulPose(this.getItemArmUseTransform(stack, player, arm, partialTicks));
    }

    /** Derived from {@link ItemInHandRenderer#applyItemArmTransform} */
    private Matrix4f getItemArmTransform(final ItemStack stack, final HumanoidArm arm) {
        final Matrix4f transform = new Matrix4f();
        final int i = arm == HumanoidArm.RIGHT ? 1 : -1;
        transform.translate((float) i * 0.56f, -0.52f, -0.72f);
        return transform;
    }

    /** Derived from {@link ItemInHandRenderer#applyItemArmTransform} */
    protected Matrix4f getItemArmEquipTransform(final ItemStack stack, final HumanoidArm arm,
            final float equippedProgress) {
        final Matrix4f transform = new Matrix4f();
        transform.translate(0f, equippedProgress * -0.6f, 0f);
        return transform;
    }

    /**
     * Returns the transform to apply to the player's arm based on their
     * current attack strength.
     * 
     * @param stack          The item being held in the given arm
     * @param arm            The arm being posed
     * @param attackStrength The player's current attack strength
     * @return The transform to apply to the player's arm.
     */
    protected Matrix4f getItemArmRecoverTransform(final ItemStack stack,
            final HumanoidArm arm, final float attackStrength) {
        final CCItem_ ccitem = CCItem_.get(stack.getItem());
        final @Nullable WeaponCapability weapon = ccitem.asWeapon();
        if (weapon == null
                || weapon.attackType() == AttackType.CHARGE
                || weapon.pose().isDurationScaled)
            return new Matrix4f();
        if (stack.is(CCItemTags.UPWARDS_KNOCKBACK)) {
            final Matrix4f transform = new Matrix4f();
            transform.translate(0f, (1f - attackStrength) * 0.4f, 0f);
            return transform;
        }
        return getItemArmEquipTransform(stack, arm, (1f - attackStrength));
    }

    /**
     * Returns the transform to apply to the player's arm for using the given item.
     * 
     * @param stack        The item being held in the given arm
     * @param player       The client player
     * @param arm          The arm being posed
     * @param partialTicks Partial ticks
     * @return The transform to apply to the player's arm.
     */
    protected Matrix4f getItemArmUseTransform(final ItemStack stack,
            final AbstractClientPlayer player, final HumanoidArm arm,
            final float partialTicks) {
        final CCPlayer_ ccplayer = CCPlayer_.get(player);
        final float lf = arm == HumanoidArm.RIGHT ? 1f : -1f;
        final PoseStack poseStack = new PoseStack();
        poseStack.pushPose();
        final CCItem_ ccitem = CCItem_.get(stack.getItem());
        if (ccitem.canBlock()) {
            poseStack.mulPose(Axis.YP.rotationDegrees(lf * 45f));
            poseStack.mulPose(Axis.XP.rotationDegrees(lf * -90f));
        }
        if (player.isBlocking() && ccplayer.blockingState.isWeak()) {
            final float wobbleY = Mth.sin(this.weakBlockTicks * (float) Math.PI / 5f / 10f);
            final float wobbleZ = Mth.sin(this.weakBlockTicks * (float) Math.PI / 7f / 10f);
            poseStack.translate(0f, lf * 0.005f * wobbleY, lf * 0.01f * wobbleZ);
            poseStack.mulPose(Axis.XP.rotationDegrees(lf * 1f * wobbleZ));
            this.weakBlockTicks += partialTicks;
        } else {
            this.weakBlockTicks = 0f;
        }
        return poseStack.last().pose();
    }

    /**
     * Returns the transform to apply to the player's arm for swinging with the
     * given item.
     * 
     * @param stack         The item being held in the given arm
     * @param arm           The arm being posed
     * @param swingProgress The progress [0-1) of the player's swing
     * @param partialTicks  Partial ticks
     * @return The transform to apply to the player's arm.
     */
    protected Matrix4f getItemArmSwingTransform(final ItemStack stack,
            final HumanoidArm arm, final float swingProgress, final float partialTicks) {
        final @Nullable FirstPersonSwingPose swingAnimation = FirstPersonSwingPoses.get(stack.getItem());
        if (swingAnimation == null)
            return new Matrix4f();
        final PoseStack poseStack = new PoseStack();
        poseStack.pushPose();
        swingAnimation.applyTransform(poseStack, arm, swingProgress, partialTicks);
        return poseStack.last().pose();
    }

    /**
     * Returns the transform to apply to the player's arm for charging with the
     * given item.
     * 
     * @param stack        The item being held in the given arm
     * @param arm          The arm being posed
     * @param attackCharge The progress [0-2] of the player's charge
     * @param partialTicks Partial ticks
     * @return The transform to apply to the player's arm.
     */
    protected Matrix4f getItemArmChargeTransform(final ItemStack stack, final HumanoidArm arm,
            final float attackCharge, final float partialTicks) {
        final @Nullable FirstPersonChargePose chargeAnimation = FirstPersonChargePoses.get(stack.getItem());
        if (chargeAnimation == null)
            return new Matrix4f();
        final PoseStack poseStack = new PoseStack();
        poseStack.pushPose();
        chargeAnimation.applyTransform(poseStack, arm, attackCharge, partialTicks);
        return poseStack.last().pose();
    }
}
