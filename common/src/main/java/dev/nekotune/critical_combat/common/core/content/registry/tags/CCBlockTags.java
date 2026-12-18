package dev.nekotune.critical_combat.common.core.content.registry.tags;

import dev.nekotune.critical_combat.common.CriticalCombat;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class CCBlockTags {

    public static final TagKey<Block> MINEABLE_WITH_DRILL = define("mineable_with_drill");

    public static final TagKey<Block> MINEABLE_WITH_CHAINSAW = define("mineable_with_chainsaw");

    private static TagKey<Block> define(final String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, name));
    }

    private CCBlockTags() {
    }
}
