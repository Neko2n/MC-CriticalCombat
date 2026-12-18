package dev.nekotune.critical_combat.common.util;

import java.util.function.Supplier;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@ParametersAreNonnullByDefault
public class Effect<T extends ParticleOptions> {

    @Nullable
    private final Particle<T> particle;
    @Nullable
    private final Sound sound;

    public Effect(@Nullable final Particle<T> particle, @Nullable final Sound sound) {
        this.particle = particle;
        this.sound = sound;
    }

    @Nullable
    public Particle<T> getParticle() {
        return this.particle;
    }

    @Nullable
    public Sound getSound() {
        return this.sound;
    }

    public static record Particle<T extends ParticleOptions>(
            Supplier<ParticleType<T>> particleType,
            OptionsFactory<T> optionsFactory) {

        public void spawn(final Level level, T options, Vec3 pos, final Vec3 speed) {
            this.spawn(level, false, options, pos, speed);
        }

        public void spawn(final Level level, final boolean forceAlwaysRender, T options,
                final Vec3 pos, final Vec3 speed) {
            options = optionsFactory.apply(options, level.getRandom());
            level.addParticle(options, forceAlwaysRender, pos.x(), pos.y(), pos.z(), speed.x(), speed.y(), speed.z());
        }

        @FunctionalInterface
        public static interface OptionsFactory<T extends ParticleOptions> {

            public T apply(final T defaultOptions, final RandomSource random);
        }
    }

    public static record Sound(
            Supplier<SoundEvent> sound,
            float volume,
            float pitch,
            float pitchVariance) {

        public void play(final Level level, final @Nullable Player player,
                final Vec3 pos, final SoundSource source) {
            level.playSound(player, pos.x(), pos.y(), pos.z(), this.sound().get(), source,
                    this.volume(), (float) level.getRandom().triangle(this.pitch(), this.pitchVariance()));
        }
    }
}
