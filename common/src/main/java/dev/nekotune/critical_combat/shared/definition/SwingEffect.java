package dev.nekotune.critical_combat.shared.definition;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import dev.nekotune.critical_combat.CCConfig;
import dev.nekotune.critical_combat.CriticalCombat;
import dev.nekotune.critical_combat.shared.extensions.player.CCPlayer_;
import dev.nekotune.critical_combat.util.Effect;
import net.minecraft.core.Registry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@ParametersAreNonnullByDefault
public final class SwingEffect {

    public static final ResourceKey<Registry<SwingEffect>> REGISTRY_KEY = ResourceKey.createRegistryKey(
            ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "swing_effect"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SwingEffect> STREAM_CODEC = ByteBufCodecs
            .registry(REGISTRY_KEY);

    private final Effect<SlashParticleOptions> effect;

    public SwingEffect(final Effect<SlashParticleOptions> effect) {
        this.effect = effect;
    }

    /**
     * Plays swinging particles and sounds in front of the given entity.
     * 
     * @param entity The entity to play the effects at
     */
    public void play(final Entity entity) {
        final Level level = entity.level();

        @Nullable
        Player player = null;
        boolean flipped = false;
        if (entity instanceof final Player p) {
            player = p;
            flipped = CCPlayer_.get(p).slashDirection.isSlashFlipped();
            if (p.getMainArm() == HumanoidArm.LEFT)
                flipped = !flipped;
        }

        final Vec3 offset = new Vec3(0D, -0.4D, 1.5D);
        final Vec3 position = entity.getEyePosition().add(offset
                .xRot(-entity.getXRot() * Mth.DEG_TO_RAD)
                .yRot(-entity.getYRot() * Mth.DEG_TO_RAD));

        final @Nullable Effect.Particle<SlashParticleOptions> particle = this.effect.getParticle();
        if (particle != null && CCConfig.SWING_PARTICLES.get()) {
            final float yaw = entity.getYRot();
            final float pitch = entity.getXRot();
            final var particleOptions = new SlashParticleOptions(particle.particleType().get(),
                    entity.getId(), flipped, yaw, pitch, 0f, 2f, offset);
            particle.spawn(level, particleOptions, position, Vec3.ZERO);
        }

        final @Nullable Effect.Sound sound = effect.getSound();
        if (sound != null && CCConfig.SWING_SOUNDS.get()) {
            sound.play(level, player, position, entity.getSoundSource());
        }
    }
}
