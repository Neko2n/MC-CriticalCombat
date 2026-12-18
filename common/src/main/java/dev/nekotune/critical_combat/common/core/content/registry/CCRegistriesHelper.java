package dev.nekotune.critical_combat.common.core.content.registry;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.common.core.content.registry.custom.CCHitEffects;
import dev.nekotune.critical_combat.common.core.content.registry.custom.CCSwingEffects;
import dev.nekotune.critical_combat.common.core.definition.WeaponCapability;

public interface CCRegistriesHelper {

    public static void createDynamicRegistries() {
        Platform.get().createDynamicRegistry(WeaponCapability.DYNAMIC_REGISTRY_KEY, WeaponCapability.DIRECT_CODEC);
    }

    public static void registerAll() {
        CCItems.ITEMS.register();
        CCSoundEvents.SOUND_EVENTS.register();
        CCParticleTypes.PARTICLE_TYPES.register();
        CCHitEffects.HIT_EFFECTS.register();
        CCSwingEffects.SWING_EFFECTS.register();
    }
}
