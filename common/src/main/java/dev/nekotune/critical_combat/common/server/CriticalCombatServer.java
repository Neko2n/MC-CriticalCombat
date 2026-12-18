package dev.nekotune.critical_combat.common.server;

import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import dev.nekotune.critical_combat.platform.Platform;

public interface CriticalCombatServer {

    public static void init() {
        
        // Register server network payload receivers
        ServerNetworkHandler.registerPayloadHandlers();

        // Hook up server-to-client replication of weapon type mappings
        Platform.get().events().onDatapackSyncEvent().subscribe(payload -> {
            CCItem_.syncToClient(payload.player());
        });

        Platform.get().events().onRegisterReloadListenersEvent().subscribe(payload -> {
            payload.registrar().register(WeaponDataManager.ID, WeaponDataManager::new);
        });
    }
}
