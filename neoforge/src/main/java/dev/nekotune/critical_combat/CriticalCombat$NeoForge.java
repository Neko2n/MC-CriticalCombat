package dev.nekotune.critical_combat;

import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.platform.PlatformHelper$NeoForge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(CriticalCombat.MOD_ID)
public class CriticalCombat$NeoForge {

    public CriticalCombat$NeoForge(final IEventBus eventBus, final ModContainer container) {
        Platform.init(new PlatformHelper$NeoForge(eventBus, container));
        container.registerConfig(ModConfig.Type.COMMON, CCConfig.SPEC);
        CriticalCombat.init();
    }
}
