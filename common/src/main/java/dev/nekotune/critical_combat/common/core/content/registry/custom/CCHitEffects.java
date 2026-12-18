package dev.nekotune.critical_combat.common.core.content.registry.custom;

import java.util.function.Supplier;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.platform.RegistryProvider;
import dev.nekotune.critical_combat.common.core.definition.HitEffect;
import dev.nekotune.critical_combat.common.util.Effect;
import dev.nekotune.critical_combat.common.core.content.CCRegistries;
import dev.nekotune.critical_combat.common.core.content.registry.CCSoundEvents;

public final class CCHitEffects {

    public static final RegistryProvider<HitEffect> HIT_EFFECTS = Platform.get()
            .openRegistry(() -> CCRegistries.HIT_EFFECTS);

    public static final Supplier<HitEffect> CUT = HIT_EFFECTS.define("cut", () -> new HitEffect(
            new Effect<>(
                    null,
                    new Effect.Sound(CCSoundEvents.CUT, 0.25f, 1f, 0.1f))));

    public static final Supplier<HitEffect> SMALL_CUT = HIT_EFFECTS.define("small_cut", () -> new HitEffect(
            new Effect<>(
                    null,
                    new Effect.Sound(CCSoundEvents.SMALL_CUT, 0.25f, 1.4f, 0.2f))));

    public static final Supplier<HitEffect> SPEAR_STAB = HIT_EFFECTS.define("spear_stab", () -> new HitEffect(
            new Effect<>(
                    null,
                    new Effect.Sound(CCSoundEvents.SPEAR_STAB, 1f, 1f, 0.1f))));

    private CCHitEffects() {
    }
}
