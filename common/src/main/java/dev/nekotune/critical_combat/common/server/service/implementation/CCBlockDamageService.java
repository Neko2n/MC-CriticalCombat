package dev.nekotune.critical_combat.common.server.service.implementation;

import java.util.Map;

import dev.nekotune.critical_combat.common.server.BlockDamageData;
import dev.nekotune.critical_combat.common.server.service.IBlockDamageService;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The default implementation of {@link IBlockDamageService}
 */
public final class CCBlockDamageService implements IBlockDamageService {

    public CCBlockDamageService() {
    }

    @Override
    public Map<BlockState, BlockDamageData> blockDamageData() {
        throw new UnsupportedOperationException("Unimplemented method 'blockDamageData'");
    }
}
