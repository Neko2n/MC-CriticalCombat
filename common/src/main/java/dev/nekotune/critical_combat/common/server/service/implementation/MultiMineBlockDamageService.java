package dev.nekotune.critical_combat.common.server.service.implementation;

import dev.nekotune.critical_combat.common.server.service.IBlockDamageService;
import net.minecraft.server.MinecraftServer;

/**
 * The implementation of {@link IBlockDamageService} which uses the persistent
 * block damage system from the MultiMine mod.
 */
public final class MultiMineBlockDamageService implements IBlockDamageService {

    private final MinecraftServer server;

    public MultiMineBlockDamageService(final MinecraftServer server) {
        this.server = server;
    }

    @Override
    public MinecraftServer server() {
        return this.server;
    }
}
