package dev.nekotune.critical_combat;

import dev.nekotune.critical_combat.platform.Platform;

public final class CCDependencies {

    public static final CCDependency BETTER_COMBAT = new CCDependency("better_combat");

    private CCDependencies() {
    }

    public static record CCDependency(String modId) {

        public boolean isLoaded() {
            return Platform.get().isModLoaded(this.modId());
        }
    }
}
