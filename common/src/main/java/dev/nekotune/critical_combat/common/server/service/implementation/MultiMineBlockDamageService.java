package dev.nekotune.critical_combat.common.server.service.implementation;

import java.util.Map;

import dev.nekotune.critical_combat.common.server.BlockDamageData;
import dev.nekotune.critical_combat.common.server.service.IBlockDamageService;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The implementation of {@link IBlockDamageService} which uses the persistent
 * block damage system from the MultiMine mod.
 */
public final class MultiMineBlockDamageService implements IBlockDamageService {

    public MultiMineBlockDamageService() {
    }

    @Override
    public Map<BlockState, BlockDamageData> blockDamageData() {
        throw new UnsupportedOperationException("Unimplemented method 'blockDamageData'");
    }
}
