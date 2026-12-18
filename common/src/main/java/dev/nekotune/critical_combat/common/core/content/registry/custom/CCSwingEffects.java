package dev.nekotune.critical_combat.common.core.content.registry.custom;

import java.util.function.Supplier;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.platform.RegistryProvider;
import dev.nekotune.critical_combat.common.core.definition.SlashParticleOptions;
import dev.nekotune.critical_combat.common.core.definition.SwingEffect;
import dev.nekotune.critical_combat.common.util.Effect;
import dev.nekotune.critical_combat.common.core.content.CCRegistries;
import dev.nekotune.critical_combat.common.core.content.registry.CCParticleTypes;
import dev.nekotune.critical_combat.common.core.content.registry.CCSoundEvents;
import net.minecraft.world.phys.Vec3;

public final class CCSwingEffects {

    public static final RegistryProvider<SwingEffect> SWING_EFFECTS = Platform.get()
            .openRegistry(() -> CCRegistries.SWING_EFFECTS);

    public static final Supplier<SwingEffect> BASIC = SWING_EFFECTS.define("basic", () -> new SwingEffect(
            new Effect<>(
                    null,
                    new Effect.Sound(CCSoundEvents.BASIC_SWING, 0.25f, 0.8f, 0.1f))));

    public static final Supplier<SwingEffect> SLASH = SWING_EFFECTS.define("slash", () -> new SwingEffect(
            new Effect<>(
                    new Effect.Particle<>(
                            CCParticleTypes.SLASH,
                            (options, random) -> new SlashParticleOptions(
                                    options.type(),
                                    options.followEntityId(),
                                    options.flipped(),
                                    options.yaw(),
                                    options.pitch(),
                                    options.roll(),
                                    options.scale(),
                                    options.offset().add(
                                            new Vec3(0f, -0.2f, 0f)))),
                    new Effect.Sound(CCSoundEvents.SLASH, 0.25f, 1f, 0.1f))));

    public static final Supplier<SwingEffect> SMALL_SLASH = SWING_EFFECTS.define("small_slash", () -> new SwingEffect(
            new Effect<>(
                    new Effect.Particle<>(
                            CCParticleTypes.SMALL_SLASH,
                            (options, random) -> new SlashParticleOptions(
                                    options.type(),
                                    options.followEntityId(),
                                    options.flipped(),
                                    options.yaw(),
                                    options.pitch(),
                                    options.roll() + (float) random.triangle(0D, 10D),
                                    options.scale(),
                                    options.offset().add(
                                            new Vec3(0f, -0.1f, -0.1f)))),
                    new Effect.Sound(CCSoundEvents.SMALL_SLASH, 0.25f, 1.4f, 0.1f))));

    public static final Supplier<SwingEffect> SPEAR = SWING_EFFECTS.define("spear", () -> new SwingEffect(
            new Effect<>(
                    new Effect.Particle<>(
                            CCParticleTypes.SPEAR_STAB,
                            (options, random) -> {
                                final float f = (options.flipped() ? -1f : 1f);
                                return new SlashParticleOptions(
                                        options.type(),
                                        options.followEntityId(),
                                        options.flipped(),
                                        options.yaw() - 2f * f,
                                        options.pitch() + 8f,
                                        options.roll() - 80f * f,
                                        options.scale(),
                                        options.offset().add(
                                                new Vec3(-0.5f * f, 0.1f, 0.2f)));
                            }),
                    new Effect.Sound(CCSoundEvents.SPEAR_THRUST, 1f, 1f, 0.1f))));

    public static final Supplier<SwingEffect> HEAVY = SWING_EFFECTS.define("heavy", () -> new SwingEffect(
            new Effect<>(
                    null,
                    new Effect.Sound(CCSoundEvents.HEAVY_SWING, 0.25f, 0.8f, 0.1f))));

    public static final Supplier<SwingEffect> DRILL = SWING_EFFECTS.define("drill", () -> new SwingEffect(
            new Effect<>(
                    null,
                    // TODO drill sounds
                    new Effect.Sound(CCSoundEvents.SMALL_SLASH, 0.25f, 0.8f, 0.1f))));

    private CCSwingEffects() {
    }
}
