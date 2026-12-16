package dev.nekotune.critical_combat.client.model.poses;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.nekotune.critical_combat.CCConfig;
import dev.nekotune.critical_combat.shared.extensions.CCItem_;
import dev.nekotune.critical_combat.shared.content.registry.tags.CCItemTags;
import dev.nekotune.critical_combat.shared.definition.WeaponCapability;
import dev.nekotune.critical_combat.util.Ease;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.ItemLike;

public interface FirstPersonSwingPoses {

    /**
     * Returns the swing animation associated with the given item.
     * 
     * @param item The item to look up the swing animation for
     * @return SwingAnimation, or null if no swing animation is associated with the
     *         given item
     */
    public static @Nullable FirstPersonSwingPose get(final ItemLike item) {
        final boolean scoops = CCConfig.TOGGLE_SCOOP_ANIMATION.get()
                && item.asItem().getDefaultInstance().is(CCItemTags.UPWARDS_KNOCKBACK);
        final CCItem_ ccitem = CCItem_.get(item);
        final @Nullable WeaponCapability heldWeapon = ccitem.getWeaponCapability();
        if (heldWeapon != null) {
            return switch (heldWeapon.pose()) {
                case SLASH -> FirstPersonSwingPoses.SLASH;
                case QUICK_SLASH -> FirstPersonSwingPoses.QUICK_SLASH;
                case SPEAR -> FirstPersonSwingPoses.STAB;
                case TRIDENT -> FirstPersonSwingPoses.STAB;
                default -> scoops ? FirstPersonSwingPoses.SCOOP : FirstPersonSwingPoses.WHACK;
            };
        }
        return null;
    }

    /** Derived from vanilla's default swinging animation */
    public static FirstPersonSwingPose WHACK = (final PoseStack poseStack, final HumanoidArm arm,
            final float swingProgress, final float partialTicks) -> {
        final int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        final float exp = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
        final float sqr = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
        final float linear = Mth.sin(swingProgress * (float) Math.PI);
        
        // Whacking animation
        final float x = -0.4f * sqr;
        final float y = 0.2f * Mth.sin(Mth.sqrt(swingProgress) * (float) (Math.PI * 2));
        final float z = -0.2f * linear;
        poseStack.translate((float) side * x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees((float) side * (45f + exp * -20f)));
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) side * sqr * -20f));
        poseStack.mulPose(Axis.XP.rotationDegrees(sqr * -80f));
        poseStack.mulPose(Axis.YP.rotationDegrees((float) side * -45f));
    };

    // Swings more sideways along the "blade" of the weapon
    public static FirstPersonSwingPose SLASH = (final PoseStack poseStack, final HumanoidArm arm,
            final float swingProgress, final float partialTicks) -> {
        final float side = arm == HumanoidArm.RIGHT ? 1f : -1f;
        final float exp = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
        final float sqr = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
        final float linear = Mth.sin(swingProgress * (float) Math.PI);
        
        // Whacking animation
        float x = -0.5f * sqr;
        float y = 0.2f * Mth.sin(Mth.sqrt(swingProgress) * (float) (Math.PI * 2));
        float z = -0.3f * linear;
        y += -0.1f * exp;
        z += 0.4f * Mth.sin(sqr * (float) Math.PI);
        poseStack.translate(side * x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * (45f + exp * -20f)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * sqr * -100f));
        poseStack.mulPose(Axis.XP.rotationDegrees(sqr * -110f));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -45f));
    };

    // Like slash, but tuned for weapons without an attack cooldown
    public static FirstPersonSwingPose QUICK_SLASH = (final PoseStack poseStack, final HumanoidArm arm,
            final float swingProgress, final float partialTicks) -> {
        final float swingDistExp = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
        poseStack.translate(0f, -0.3f * swingDistExp, 0f);
        SLASH.applyTransform(poseStack, arm, swingProgress, partialTicks);
    };

    /** Copied from vanilla's spear stab animation in 1.21.11+ */
    public static FirstPersonSwingPose STAB = (final PoseStack poseStack, final HumanoidArm arm,
            final float swingProgress, final float partialTicks) -> {
        final float windup = (float) Ease.inOutSine(keyframe(swingProgress, 0f, 0.05f));
        final float thrust = (float) Ease.outBack(keyframe(swingProgress, 0.05f, 0.2f));
        final float recover = (float) Ease.inOutExpo(keyframe(swingProgress, 0.4f, 1.0f));
        final int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        
        // Stabbing animation
        poseStack.translate(side * 0.1f * (windup - thrust), -0.075f * (windup - recover), 0.65f * (windup - thrust));
        poseStack.mulPose(Axis.XP.rotationDegrees(-70.0f * (windup - recover)));
        poseStack.translate(0f, 0f, 0.25f * (windup - recover));
    };

    // Whack, but mostly inverted
    public static FirstPersonSwingPose SCOOP = (final PoseStack poseStack, final HumanoidArm arm,
            float swingProgress, final float partialTicks) -> {
        final float flipFlat = (float) Ease.inOutSine(keyframe(swingProgress, 0f, 0.05f));
        final float flipBack = (float) Ease.inOutSine(keyframe(swingProgress, 0.7f, 1f));
        swingProgress = 1 - swingProgress;
        final float side = arm == HumanoidArm.RIGHT ? 1f : -1f;
        final float exp = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
        final float sqr = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
        final float linear = Mth.sin(swingProgress * (float) Math.PI);
        
        // Scooping animation
        float x = -0.4f * sqr;
        float y = 0.4f * sqr;
        float z = -0.2f * linear;
        // y += 0.2f * Mth.sin(Mth.sqrt(swingProgress) * (float) (Math.PI * 2));
        poseStack.translate(side * x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * (45f + sqr * -20f)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * exp * -20f));
        poseStack.mulPose(Axis.XP.rotationDegrees(exp * -120f));
        poseStack.mulPose(Axis.XP.rotationDegrees(sqr * 40f));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -45f));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * 90f * (flipFlat - flipBack)));
    };

    private static float keyframe(final float t, final float start, final float end) {
        return Mth.clamp(Mth.inverseLerp(t, start, end), 0f, 1f);
    }

    @FunctionalInterface
    public static interface FirstPersonSwingPose {
        public void applyTransform(final PoseStack poseStack, final HumanoidArm arm,
                final float swingProgress, final float partialTicks);
    }
}
