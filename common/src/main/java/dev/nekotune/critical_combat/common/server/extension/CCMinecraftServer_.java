package dev.nekotune.critical_combat.common.server.extension;

import javax.annotation.ParametersAreNonnullByDefault;

import dev.nekotune.critical_combat.common.CCDependencies;
import dev.nekotune.critical_combat.common.server.service.IBlockDamageService;
import dev.nekotune.critical_combat.common.server.service.implementation.CCBlockDamageService;
import dev.nekotune.critical_combat.common.server.service.implementation.MultiMineBlockDamageService;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.mixin.minecraft.common.MinecraftServerMixin;
import net.minecraft.server.MinecraftServer;

/**
 * Extended logic applied to minecraft servers.
 *
 * @see MinecraftServerMixin
 */
@ParametersAreNonnullByDefault
public final class CCMinecraftServer_ {

    @SuppressWarnings("unchecked")
    public static CCMinecraftServer_ get(final MinecraftServer server) {
        return ((ClassExtensionMixin<CCMinecraftServer_>) server).critical_combat$getExtension();
    }

    public final MinecraftServer server;
    private final IBlockDamageService blockDamage;

    public CCMinecraftServer_(final MinecraftServer server) {
        this.server = server;
        this.blockDamage = CCDependencies.MULTI_MINE.isLoaded()
                ? new MultiMineBlockDamageService(server)
                : new CCBlockDamageService(server);
    }

    /**
     * @return The manager implementation for persistent block damage.
     * @apiNote Inject into this method with a mixin to use your own implementation.
     */
    public IBlockDamageService blockDamage() {
        return this.blockDamage;
    }
}
