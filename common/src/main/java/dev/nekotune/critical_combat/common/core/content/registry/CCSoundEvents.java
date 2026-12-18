package dev.nekotune.critical_combat.common.core.content.registry;

import java.util.function.Supplier;

import dev.nekotune.critical_combat.common.CriticalCombat;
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

    /** Sound for when you block an attack with a BLADE-type weapon */
    public static final Supplier<SoundEvent> BLADE_BLOCK = define("blade_block");

    /** Sound cue for charging a heavy attack past the swing threshold */
    public static final Supplier<SoundEvent> HEAVY_CHARGE_SWING = define("heavy_charge_swing");

    /** Sound cue for charging a heavy attack past the critical hit threshold */
    public static final Supplier<SoundEvent> HEAVY_CHARGE_CRIT = define("heavy_charge_crit");

    /** Attack sound for BASIC-type weapons */
    public static final Supplier<SoundEvent> BASIC_SWING = define("basic_swing");

    /** Attack sound for HEAVY-type weapons */
    public static final Supplier<SoundEvent> HEAVY_SWING = define("heavy_swing");

    /** Attack sound for LIGHT-type weapons */
    public static final Supplier<SoundEvent> SMALL_SLASH = define("small_slash");

    /** Attack sound for BLADE-type weapons */
    public static final Supplier<SoundEvent> SLASH = define("slash");

    /** Attack sound for POLEARM-type weapons */
    public static final Supplier<SoundEvent> SPEAR_THRUST = define("spear_thrust");

    /** Hit sound for BLADE-type weapons */
    public static final Supplier<SoundEvent> CUT = define("cut");

    /** Hit sound for LIGHT-type weapons */
    public static final Supplier<SoundEvent> SMALL_CUT = define("small_cut");

    /** Hit sound for POLEARM-type weapons */
    public static final Supplier<SoundEvent> SPEAR_STAB = define("spear_stab");

    private static Supplier<SoundEvent> define(final String name) {
        final ResourceLocation location = ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, name);
        return SOUND_EVENTS.define(name, () -> SoundEvent.createVariableRangeEvent(location));
    }
}
