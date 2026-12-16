package dev.nekotune.critical_combat.shared.content;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.shared.definition.HitEffect;
import dev.nekotune.critical_combat.shared.definition.SwingEffect;
import net.minecraft.core.Registry;

public final class CCRegistries {

    public static final Registry<SwingEffect> SWING_EFFECTS = Platform.get()
            .createRegistry(SwingEffect.REGISTRY_KEY);
            
    public static final Registry<HitEffect> HIT_EFFECTS = Platform.get()
            .createRegistry(HitEffect.REGISTRY_KEY);
    
    private CCRegistries() {
    }
}
