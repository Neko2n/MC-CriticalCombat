package dev.nekotune.critical_combat.shared.registry;

import java.util.function.Supplier;

import dev.nekotune.critical_combat.CriticalCombat;
import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.platform.RegistryProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/**
 * Sounds registry for {@link CriticalCombat}
 */
public interface CCSoundEvents {

    public static final RegistryProvider<SoundEvent> SOUND_EVENTS = Platform.get()
            .openRegistry(() -> BuiltInRegistries.SOUND_EVENT);

    /** Attack sound for BASIC-type weapons */
    public static final Supplier<SoundEvent> BASIC_ATTACK = define("basic_attack");

    /** Attack sound for LIGHT-type weapons */
    public static final Supplier<SoundEvent> LIGHT_ATTACK = define("light_attack");

    /** Hit sound for LIGHT-type weapons */
    public static final Supplier<SoundEvent> LIGHT_HIT = define("light_hit");

    /** Attack sound for BLADE-type weapons */
    public static final Supplier<SoundEvent> BLADE_ATTACK = define("blade_attack");

    /** Hit sound for BLADE-type weapons */
    public static final Supplier<SoundEvent> BLADE_HIT = define("blade_hit");

    /** Sound for when you block an attack with a BLADE-type weapon */
    public static final Supplier<SoundEvent> BLADE_BLOCK = define("blade_block");

    /** Attack sound for POLEARM-type weapons */
    public static final Supplier<SoundEvent> POLEARM_ATTACK = define("polearm_attack");

    /** Hit sound for POLEARM-type weapons */
    public static final Supplier<SoundEvent> POLEARM_HIT = define("polearm_hit");

    /** Attack sound for HEAVY-type weapons */
    public static final Supplier<SoundEvent> HEAVY_ATTACK = define("heavy_attack");

    /** Sound cue for charging a heavy attack past the swing threshold */
    public static final Supplier<SoundEvent> HEAVY_CHARGE_SWING = define("heavy_charge_swing");

    /** Sound cue for charging a heavy attack past the critical hit threshold */
    public static final Supplier<SoundEvent> HEAVY_CHARGE_CRIT = define("heavy_charge_crit");

    private static Supplier<SoundEvent> define(final String name) {
        final ResourceLocation location = ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, name);
        return SOUND_EVENTS.define(name, () -> SoundEvent.createVariableRangeEvent(location));
    }
}
