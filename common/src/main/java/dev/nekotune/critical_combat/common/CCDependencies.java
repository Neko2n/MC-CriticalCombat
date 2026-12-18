package dev.nekotune.critical_combat.common;

import dev.nekotune.critical_combat.platform.Platform;

public final class CCDependencies {

    public static final CCDependency MULTI_MINE = new CCDependency("multimine");

    private CCDependencies() {
    }

    public static record CCDependency(String modId) {

        public boolean isLoaded() {
            return Platform.get().isModLoaded(this.modId());
        }
    }
}
