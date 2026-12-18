package dev.nekotune.critical_combat.common.server;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Stores damage data for a block.
 * 
 * @param block The block this damage data belongs to
 * @param damage The damage, in the range of [0, 1], that the block has.
 *               At 1, the block breaks.
 */
public record BlockDamageData(
        BlockState block,
        float damage) {

}
