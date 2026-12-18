package dev.nekotune.critical_combat.common.server.service.implementation;

import java.util.HashMap;
import java.util.Map;

import dev.nekotune.critical_combat.common.server.BlockDamageData;
import dev.nekotune.critical_combat.common.server.service.IBlockDamageService;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The default implementation of {@link IBlockDamageService}
 */
public final class CCBlockDamageService implements IBlockDamageService {

    private final HashMap<BlockState, BlockDamageData> blockDamageData = new HashMap<>();

    public CCBlockDamageService() {
    }

    @Override
    public Map<BlockState, BlockDamageData> blockDamageData() {
        return this.blockDamageData;
    }
}
