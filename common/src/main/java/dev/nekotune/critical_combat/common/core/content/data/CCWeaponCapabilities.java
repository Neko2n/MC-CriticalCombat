package dev.nekotune.critical_combat.common.core.content.data;

import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.common.core.definition.WeaponCapability;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

public final class CCWeaponCapabilities {

    public static final ResourceKey<WeaponCapability> BASIC = key("basic");
    public static final ResourceKey<WeaponCapability> SWORD = key("sword");
    public static final ResourceKey<WeaponCapability> KNIFE = key("knife");
    public static final ResourceKey<WeaponCapability> HEAVY = key("heavy");
    public static final ResourceKey<WeaponCapability> SPEAR = key("spear");
    public static final ResourceKey<WeaponCapability> TRIDENT = key("trident");
    public static final ResourceKey<WeaponCapability> DRILL = key("drill");

    private static ResourceKey<WeaponCapability> key(final String name) {
        return ResourceKey.create(WeaponCapability.DYNAMIC_REGISTRY_KEY,
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, name));
    }

    private CCWeaponCapabilities() {
    }
}
