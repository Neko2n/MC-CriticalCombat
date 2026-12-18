package dev.nekotune.critical_combat.common.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.common.core.content.data.CCWeaponCapabilities;
import dev.nekotune.critical_combat.common.core.definition.WeaponCapability;
import dev.nekotune.critical_combat.common.core.definition.item.ChainsawItem;
import dev.nekotune.critical_combat.common.core.definition.item.DaggerItem;
import dev.nekotune.critical_combat.common.core.definition.item.DrillItem;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Manages loading weapon data mappings for {@link CriticalCombat}
 */
@ParametersAreNonnullByDefault
public final class WeaponDataManager extends SimplePreparableReloadListener<Map<Item, ResourceKey<WeaponCapability>>> {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "weapon_data");
    private static final ResourceLocation FILE = ResourceLocation
            .fromNamespaceAndPath(CriticalCombat.MOD_ID, "weapon_overrides.json");

    private static Map<Item, ResourceKey<WeaponCapability>> defaultMappings() {
        if (!CCConfig.PROCEDURAL_WEAPON_TYPES.get())
            return Map.of();
        final HashMap<Item, ResourceKey<WeaponCapability>> mappings = new HashMap<>();
        for (final Item item : BuiltInRegistries.ITEM) {
            final @Nullable ResourceKey<WeaponCapability> type = defaultType(item);
            if (type != null) {
                mappings.put(item, type);
            }
        }
        return Map.copyOf(mappings);
    }

    private static @Nullable ResourceKey<WeaponCapability> defaultType(final Item item) {
        // BLADE to weapons extending from SwordItem,
        // POLEARM to weapons extending from SpearItem or TridentItem,
        // LIGHT to weapons extending from KnifeItem,
        // HEAVY to weapons extending from HammerItem or MaceItem,
        // POLEARM to weapons extending from ProjectileItem,
        // LIGHT to weapons with >= 2.0 attack speed,
        // HEAVY to weapons with <= 0.6 attack speed,
        // BASIC to all other items that deal increased damage

        // Class-based mappings
        if (item instanceof SwordItem)
            return CCWeaponCapabilities.SWORD;
        if (item instanceof TridentItem /* || item instanceof SpearItem */)
            return CCWeaponCapabilities.TRIDENT;
        if (item instanceof MaceItem /* || item instanceof HammerItem */)
            return CCWeaponCapabilities.HEAVY;
        if (item instanceof DaggerItem)
            return CCWeaponCapabilities.KNIFE;
        if (item instanceof DrillItem
                || item instanceof ChainsawItem)
            return CCWeaponCapabilities.DRILL;
        if (item instanceof HoeItem
                || item instanceof AxeItem
                || item instanceof ShovelItem
                || item instanceof PickaxeItem)
            return CCWeaponCapabilities.BASIC;

        // Attribute-based mappings
        boolean isWeapon = false;
        final AttributeInstance attackSpeed = new AttributeInstance(Attributes.ATTACK_SPEED, $ -> {
        });
        final ItemAttributeModifiers modifiers = item.components()
                .getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        for (final ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (entry.slot() != EquipmentSlotGroup.MAINHAND)
                continue;
            if (entry.attribute().value() == Attributes.ATTACK_DAMAGE.value()) {
                isWeapon = true;
            } else if (entry.attribute().value() == attackSpeed.getAttribute().value()) {
                attackSpeed.addOrUpdateTransientModifier(entry.modifier());
            }
        }
        if (isWeapon) {
            if (item instanceof ProjectileItem)
                return CCWeaponCapabilities.SPEAR;
            if (attackSpeed.getValue() >= 2.0f)
                return CCWeaponCapabilities.KNIFE;
            if (attackSpeed.getValue() <= 0.6f)
                return CCWeaponCapabilities.HEAVY;
            return CCWeaponCapabilities.BASIC;
        }

        return null;
    }

    private final HolderLookup.Provider registries;
    private boolean hasErrors = false;

    public WeaponDataManager(final HolderLookup.Provider registries) {
        this.registries = registries;
    }

    /**
     * @return True if there were errors loading WeaponCapability mappings from JSON
     *         data
     */
    public boolean hadErrorsLoading() {
        return this.hasErrors;
    }

    @Override
    protected Map<Item, ResourceKey<WeaponCapability>> prepare(final ResourceManager manager,
            final ProfilerFiller profiler) {
        this.hasErrors = false;
        final Map<Item, ResourceKey<WeaponCapability>> result = new IdentityHashMap<>();
        for (final Resource resource : manager.getResourceStack(FILE)) {
            try (BufferedReader reader = resource.openAsReader()) {
                final JsonElement json = JsonParser.parseReader(reader);
                final WeaponTypesData data = WeaponTypesData.CODEC.parse(JsonOps.INSTANCE, json)
                        .getOrThrow(JsonParseException::new);
                if (data.replace())
                    result.clear();
                result.putAll(data.values());
            } catch (IOException | RuntimeException e) {
                CriticalCombat.LOG.error("Failed to load {} from pack {}", FILE, resource.sourcePackId(), e);
                this.hasErrors = true;
            }
        }
        return result;
    }

    @Override
    protected void apply(final Map<Item, ResourceKey<WeaponCapability>> prepared, final ResourceManager manager,
            final ProfilerFiller profiler) {
        final HashMap<Item, ResourceKey<WeaponCapability>> mappings = new HashMap<>(defaultMappings());
        mappings.putAll(prepared);
        CCItem_.setMappings(mappings, this.registries);
    }

    /**
     * Data structure for the {@link WeaponDataManager#FILE WeaponCapability
     * overrides JSON file}
     */
    private static record WeaponTypesData(boolean replace, Map<Item, ResourceKey<WeaponCapability>> values) {

        private static final Codec<Map<Item, ResourceKey<WeaponCapability>>> VALUES_CODEC = Codec
                .unboundedMap(ResourceLocation.CODEC, WeaponCapability.KEY_CODEC)
                .xmap(WeaponTypesData::resolve, WeaponTypesData::unresolve);

        public static final Codec<WeaponTypesData> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.optionalFieldOf("replace", false).forGetter(WeaponTypesData::replace),
                VALUES_CODEC.fieldOf("values").forGetter(WeaponTypesData::values))
                .apply(i, WeaponTypesData::new));

        private static Map<Item, ResourceKey<WeaponCapability>> resolve(
                final Map<ResourceLocation, ResourceKey<WeaponCapability>> raw) {
            final Map<Item, ResourceKey<WeaponCapability>> resolved = new IdentityHashMap<>();
            raw.forEach((id, type) -> BuiltInRegistries.ITEM.getOptional(id).ifPresentOrElse(
                    item -> resolved.put(item, type),
                    () -> {
                        if (Platform.get().isModLoaded(id.getNamespace())) {
                            CriticalCombat.LOG.warn("No item found with ID \"{}\"; skipping", id);
                        }
                    }));
            return resolved;
        }

        private static Map<ResourceLocation, ResourceKey<WeaponCapability>> unresolve(
                final Map<Item, ResourceKey<WeaponCapability>> values) {
            final Map<ResourceLocation, ResourceKey<WeaponCapability>> raw = new LinkedHashMap<>();
            values.forEach((item, type) -> raw.put(BuiltInRegistries.ITEM.getKey(item), type));
            return raw;
        }
    }
}
