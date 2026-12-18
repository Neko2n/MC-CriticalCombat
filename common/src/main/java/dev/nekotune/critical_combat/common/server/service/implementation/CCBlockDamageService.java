package dev.nekotune.critical_combat.common.server.service.implementation;

import dev.nekotune.critical_combat.common.server.service.IBlockDamageService;
import net.minecraft.server.MinecraftServer;

/**
 * The default implementation of {@link IBlockDamageService}
 */
public final class CCBlockDamageService implements IBlockDamageService {

    private final MinecraftServer server;

    public CCBlockDamageService(final MinecraftServer server) {
        this.server = server;
    }

    @Override
    public MinecraftServer server() {
        return this.server;
    }
}
