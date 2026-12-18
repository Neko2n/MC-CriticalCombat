package dev.nekotune.critical_combat.common.core.definition.item;

import dev.nekotune.critical_combat.common.core.content.registry.tags.CCBlockTags;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Tier;

public class DrillItem extends DiggerItem {

    public DrillItem(final Tier tier, final Properties properties) {
        super(tier, CCBlockTags.MINEABLE_WITH_DRILL, properties);
    }
    
}
