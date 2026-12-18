package dev.nekotune.critical_combat.common.core.content.registry;

import java.util.function.Supplier;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.platform.RegistryProvider;
import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.common.core.definition.SlashParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Particles registry for {@link CriticalCombat}
 */
public interface CCParticleTypes {

    public static final RegistryProvider<ParticleType<?>> PARTICLE_TYPES = Platform.get()
            .openRegistry(() -> BuiltInRegistries.PARTICLE_TYPE);

    /** Swing particle for LIGHT-type weapons */
    public static final Supplier<ParticleType<SlashParticleOptions>> SMALL_SLASH = PARTICLE_TYPES
            .define("swing/small_slash", SlashParticleOptions.Type::new);

    /** Swing particle for BLADE-type weapons */
    public static final Supplier<ParticleType<SlashParticleOptions>> SLASH = PARTICLE_TYPES
            .define("swing/slash", SlashParticleOptions.Type::new);

    /** Swing particle for POLEARM-type weapons */
    public static final Supplier<ParticleType<SlashParticleOptions>> SPEAR_STAB = PARTICLE_TYPES
            .define("swing/spear_stab", SlashParticleOptions.Type::new);
}
