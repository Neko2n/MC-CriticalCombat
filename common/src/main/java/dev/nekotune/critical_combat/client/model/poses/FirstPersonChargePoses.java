package dev.nekotune.critical_combat.client.model.poses;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.nekotune.critical_combat.common.core.content.AttackType;
import dev.nekotune.critical_combat.common.core.definition.WeaponCapability;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.ItemLike;

public class FirstPersonChargePoses {
    
    /**
     * Returns the charge animation associated with the given item.
     * 
     * @param item The item to look up the charge animation for
     * @return ChargeAnimation, or null if no charge animation is associated with the
     *         given item
     */
    public static @Nullable FirstPersonChargePose get(final ItemLike item) {
        final CCItem_ ccitem = CCItem_.get(item);
        final @Nullable WeaponCapability heldWeapon = ccitem.asWeapon();
        if (heldWeapon != null && heldWeapon.attackType() == AttackType.CHARGE) {
            return switch (heldWeapon.pose()) {
                case THRUST -> FirstPersonChargePoses.THRUST;
                default -> FirstPersonChargePoses.BASIC;
            };
        }
        return null;
    }

    public static final FirstPersonChargePose BASIC = (final PoseStack poseStack, final HumanoidArm arm,
            final float attackCharge, final float partialTicks) -> {
        final float charge = Math.min(attackCharge, 1f);
        final float overcharge = Math.max(attackCharge - 1f, 0f);
        poseStack.translate(0f, charge * charge * 0.1f, charge * charge * 0.1f);
        poseStack.translate(0f, overcharge * overcharge * 0.05f, overcharge * overcharge * 0.05f);
        poseStack.mulPose(Axis.XP.rotationDegrees(charge * charge * 5f));
        poseStack.mulPose(Axis.XP.rotationDegrees(overcharge * overcharge * 2f));
    };

    public static final FirstPersonChargePose THRUST = (final PoseStack poseStack, final HumanoidArm arm,
            final float attackCharge, final float partialTicks) -> {
        final float f = arm == HumanoidArm.RIGHT ? 1f : -1f;
        final float charge = Math.min(attackCharge, 1f);
        final float overcharge = Math.max(attackCharge - 1f, 0f);
        final float windup = Mth.sqrt(charge);
        poseStack.translate(windup * 0.1f * f, windup * -0.075f, windup * 0.25f);
        poseStack.translate(0f, charge * charge * 0.2f, charge * charge * 0.1f);
        poseStack.translate(0f, overcharge * overcharge * 0.05f, overcharge * overcharge * 0.05f);
        poseStack.mulPose(Axis.XP.rotationDegrees(windup * -70f));
        poseStack.mulPose(Axis.XP.rotationDegrees(charge * charge * 5f));
        poseStack.mulPose(Axis.XP.rotationDegrees(overcharge * overcharge * 2f));
    };

    @FunctionalInterface
    public static interface FirstPersonChargePose {
        public void applyTransform(final PoseStack poseStack, final HumanoidArm arm,
                final float attackCharge, final float partialTicks);
    }
}
