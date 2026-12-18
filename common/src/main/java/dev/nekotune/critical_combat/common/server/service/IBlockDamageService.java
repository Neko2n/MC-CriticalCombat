package dev.nekotune.critical_combat.common.server.service;

import java.util.Map;

import dev.nekotune.critical_combat.common.server.BlockDamageData;
import net.minecraft.world.level.block.state.BlockState;

public interface IBlockDamageService {

    public Map<BlockState, BlockDamageData> blockDamageData();
}
