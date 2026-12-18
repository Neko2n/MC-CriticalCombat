package dev.nekotune.critical_combat.common.core.content;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.common.core.definition.HitEffect;
import dev.nekotune.critical_combat.common.core.definition.SwingEffect;
import net.minecraft.core.Registry;

public final class CCRegistries {

    public static final Registry<SwingEffect> SWING_EFFECTS = Platform.get()
            .createRegistry(SwingEffect.REGISTRY_KEY);
            
    public static final Registry<HitEffect> HIT_EFFECTS = Platform.get()
            .createRegistry(HitEffect.REGISTRY_KEY);
    
    private CCRegistries() {
    }
}
