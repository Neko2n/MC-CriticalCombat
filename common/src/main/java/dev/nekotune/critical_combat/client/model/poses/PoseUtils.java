package dev.nekotune.critical_combat.client.model.poses;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.util.Mth;

public final class PoseUtils {

    /**
     * Applies the pose between from and to.
     * Ignores scale.
     * 
     * @param poseStack The pose stack to apply the pose to
     * @param from
     * @param to
     * @param t         The lerp value. 0 = from, 1 = to.
     */
    public static void blend(final PoseStack poseStack, final PoseStack from, final PoseStack to, final float t) {
        final Matrix4f a = from.last().pose();
        final Matrix4f b = to.last().pose();
        final Vector3f pos = a.getTranslation(new Vector3f())
                .lerp(b.getTranslation(new Vector3f()), t);
        final Quaternionf rot = a.getNormalizedRotation(new Quaternionf())
                .slerp(b.getNormalizedRotation(new Quaternionf()), t);
        poseStack.translate(pos.x, pos.y, pos.z);
        poseStack.mulPose(rot);
    }

    /**
     * Calculates the alpha of t between start and end.
     * 
     * @param t     The timestamp marking the progress of the animation
     * @param start The timestamp marking the beginning of this keyframe
     * @param end   The timestamp marking the end of this keyframe
     * @return The keyframed value, within [0, 1].
     */
    public static float keyframe(final float t, final float start, final float end) {
        return Mth.clamp(Mth.inverseLerp(t, start, end), 0f, 1f);
    }

    private PoseUtils() {
    }
}
