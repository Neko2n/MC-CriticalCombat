package dev.nekotune.critical_combat.client.definition;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.nekotune.critical_combat.common.core.definition.SlashParticleOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Particles for weapon slashes.
 */
@ParametersAreNonnullByDefault
public class SlashParticle extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final SlashParticleOptions options;
    private final @Nullable Entity followEntity;
    private final Vec3 offset;

    private final FacingCameraMode facingCameraMode = (quaternion, camera, partialTicks) -> {
        quaternion
                .rotationYXZ(this.globalYaw(), this.globalPitch(), 0f)
                .rotateY(this.globalRoll());
        final Vector3f normal = quaternion.transform(new Vector3f(0f, 0f, 1f));
        final Vector3f toCamera = camera.getLookVector().negate(new Vector3f());
        final Vector3f tilted = normal.lerp(toCamera, 0.1f, new Vector3f()).normalize();
        quaternion.premul(new Quaternionf().rotationTo(normal, tilted));
    };

    protected SlashParticle(final ClientLevel level, final double x, final double y, final double z,
            final SlashParticleOptions options, final float size, final int lifetime,
            final SpriteSet sprites) {
        super(level, x + options.offset().x, y + options.offset().y, z + options.offset().z);
        this.sprites = sprites;
        this.options = options;
        final @Nullable Entity followEntity = options.followEntityId() != SlashParticleOptions.NO_ENTITY
                ? level.getEntity(options.followEntityId())
                : null;
        this.followEntity = followEntity;
        this.offset = options.offset();
        this.oRoll = this.roll = 0f;
        this.lifetime = lifetime;
        this.quadSize = size * this.options.scale();
        this.hasPhysics = false;
        this.setSpriteFromAge(sprites);
        this.updatePosition();
    }

    protected float globalYaw() {
        return (float) Math.PI - this.options.yaw() * Mth.DEG_TO_RAD;
    }

    protected float globalPitch() {
        return -1f * Mth.wrapDegrees(this.options.pitch() + 90f) * Mth.DEG_TO_RAD;
    }

    protected float globalRoll() {
        return options.roll() * Mth.DEG_TO_RAD;
    }

    private void updatePosition() {
        final @Nullable Entity followEntity = this.followEntity;
        if (followEntity != null && !followEntity.isRemoved()) {
            final Vector3f offsetO = new Quaternionf()
                    .rotationYXZ(-followEntity.yRotO * Mth.DEG_TO_RAD, followEntity.xRotO * Mth.DEG_TO_RAD, 0f)
                    .transform(this.offset.toVector3f());
            final Vector3f offset = new Quaternionf()
                    .rotationYXZ(-followEntity.getYRot() * Mth.DEG_TO_RAD, followEntity.getXRot() * Mth.DEG_TO_RAD, 0f)
                    .transform(this.offset.toVector3f());
            final double eyeHeight = followEntity.getEyeHeight();
            this.xo = followEntity.xOld + offsetO.x();
            this.yo = followEntity.yOld + eyeHeight + offsetO.y();
            this.zo = followEntity.zOld + offsetO.z();
            this.setPos(followEntity.getX() + offset.x(),
                    followEntity.getY() + eyeHeight + offset.y(),
                    followEntity.getZ() + offset.z());
        } else {
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
        }
    }

    @Override
    public FacingCameraMode getFacingCameraMode() {
        return this.facingCameraMode;
    }

    @Override
    public void render(final VertexConsumer buffer, final Camera camera, final float partialTicks) {
        super.render(buffer, camera, partialTicks);
        final Quaternionf back = new Quaternionf();
        this.getFacingCameraMode().setRotation(back, camera, partialTicks);
        back.rotateY((float) Math.PI);
        this.renderRotatedQuad(buffer, camera, back, partialTicks);
    }

    @Override
    public void tick() {
        this.updatePosition();
        if (this.age++ >= this.lifetime)
            this.remove();
        else
            this.setSpriteFromAge(this.sprites);
    }

    @Override
    protected float getU0() {
        return this.options.flipped() ? super.getU1() : super.getU0();
    }

    @Override
    protected float getU1() {
        return this.options.flipped() ? super.getU0() : super.getU1();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static record Provider(SpriteSet sprites, float size, int lifetime)
            implements ParticleProvider<SlashParticleOptions> {
        @Override
        public Particle createParticle(final SlashParticleOptions options, final ClientLevel level,
                final double x, final double y, final double z,
                final double xSpeed, final double ySpeed, final double zSpeed) {
            return new SlashParticle(level, x, y, z, options, this.size, this.lifetime, this.sprites);
        }
    }
}
