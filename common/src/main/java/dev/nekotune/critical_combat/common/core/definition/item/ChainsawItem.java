package dev.nekotune.critical_combat.common.definition.item;

import dev.nekotune.critical_combat.common.content.registry.tags.CCBlockTags;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Tier;

public class ChainsawItem extends DiggerItem {

    public ChainsawItem(final Tier tier, final Properties properties) {
        super(tier, CCBlockTags.MINEABLE_WITH_CHAINSAW, properties);
    }
    
}
