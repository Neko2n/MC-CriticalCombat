package dev.nekotune.critical_combat.common.core.content.registry;

import java.util.function.Supplier;

import dev.nekotune.critical_combat.platform.RegistryProvider;
import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.common.core.definition.item.ChainsawItem;
import dev.nekotune.critical_combat.common.core.definition.item.DaggerItem;
import dev.nekotune.critical_combat.common.core.definition.item.DrillItem;
import dev.nekotune.critical_combat.platform.Platform;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;

/**
 * Items registry for {@link CriticalCombat}
 */
public final class CCItems {

    public static final RegistryProvider<Item> ITEMS = Platform.get()
            .openRegistry(() -> BuiltInRegistries.ITEM);

    public static final Supplier<Item> BLACK_SHARD;
    public static final Supplier<DaggerItem> DAGGER;
    public static final Supplier<DrillItem> DRILL;
    public static final Supplier<ChainsawItem> CHAINSAW;

    static {
        final Item.Properties blackShardProperties = new Item.Properties()
                .fireResistant()
                .rarity(Rarity.UNCOMMON);
        BLACK_SHARD = ITEMS.define("black_shard",
                () -> new Item(blackShardProperties));
        DAGGER = ITEMS.define("dagger",
                () -> new DaggerItem(blackShardProperties.attributes(DaggerItem
                        .createAttributes(2.5f, -1.8f))));
        DRILL = ITEMS.define("drill",
                () -> new DrillItem(Tiers.DIAMOND, new Item.Properties()));
        CHAINSAW = ITEMS.define("chainsaw",
                () -> new ChainsawItem(Tiers.DIAMOND, new Item.Properties()));
    }

    private CCItems() {
    }
}
