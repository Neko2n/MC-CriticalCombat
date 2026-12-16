package dev.nekotune.critical_combat.shared.extensions;

import java.util.IdentityHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import dev.nekotune.critical_combat.CriticalCombat;
import dev.nekotune.critical_combat.client.ClientNetworkHandler;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.mixin.minecraft.shared.ItemMixin;
import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.server.CriticalCombatServer;
import dev.nekotune.critical_combat.shared.content.AttackType;
import dev.nekotune.critical_combat.shared.definition.WeaponCapability;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

/**
 * Extended logic appended to Items.
 *
 * @see ItemMixin
 */
@ParametersAreNonnullByDefault
public final class CCItem_ {

    private static IdentityHashMap<Item, ResourceKey<WeaponCapability>> weaponCapabilityMappings = new IdentityHashMap<>();

    /**
     * Returns the extension associated with the given item.
     *
     * @param item The item to get the extension for
     * @return CCItem extension for the given item
     */
    @SuppressWarnings("unchecked")
    public static CCItem_ get(final ItemLike item) {
        return ((ClassExtensionMixin<CCItem_>) item).critical_combat$getExtension();
    }

    /**
     * Adds mappings of items to their WeaponTypes.
     * 
     * @param mappings Map of items to WeaponTypes
     */
    public static void setMappings(final Map<Item, ResourceKey<WeaponCapability>> mappings,
            final HolderLookup.Provider registries) {
        final var lookup = registries.lookupOrThrow(WeaponCapability.DYNAMIC_REGISTRY_KEY);
        for (final Item item : BuiltInRegistries.ITEM) {
            final @Nullable ResourceKey<WeaponCapability> key = mappings.get(item);
            final @Nullable WeaponCapability capability = key == null ? null
                    : lookup.get(key).map(Holder::value).orElse(null);
            if (key != null && capability == null)
                CriticalCombat.LOG.warn("Unknown weapon type \"{}\" for item {}", key.location(), item);
            CCItem_.get(item).weaponCapability = capability;
        }
        weaponCapabilityMappings = new IdentityHashMap<>(mappings);
    }

    /**
     * Syncs weapon type mappings data to the client.
     * 
     * @param player The ServerPlayer to sync data to
     * @see CriticalCombatServer#init()
     */
    public static void syncToClient(final ServerPlayer player) {
        final MappingsBroadcastPayload payload = new MappingsBroadcastPayload(weaponCapabilityMappings);
        Platform.get().network().sendToClient(player, payload);
    }

    public final Item item;
    private @Nullable WeaponCapability weaponCapability = null;

    public CCItem_(final Item item) {
        this.item = item;
    }

    /**
     * @return The item's weapon capability, or null if it is not a weapon.
     */
    public @Nullable WeaponCapability getWeaponCapability() {
        return this.weaponCapability;
    }

    /**
     * @return True if the item is a weapon with the given attack type, false
     *         otherwise.
     */
    public boolean isAttackType(final AttackType attackType) {
        final @Nullable WeaponCapability capability = this.getWeaponCapability();
        return capability != null && capability.attackType() == attackType;
    }

    /**
     * @return True if the item is a weapon that can block, false otherwise.
     */
    public boolean canBlock() {
        final @Nullable WeaponCapability capability = this.getWeaponCapability();
        return capability != null && capability.canBlock();
    }

    /**
     * The payload for replicating WeaponCapability mappings between the client and
     * the
     * server.
     * 
     * @param mappings Map of item registry IDs to their assigned WeaponCapabilities
     * @see ClientNetworkHandler
     */
    public static record MappingsBroadcastPayload(IdentityHashMap<Item, ResourceKey<WeaponCapability>> mappings)
            implements CustomPacketPayload {

        public static final Type<MappingsBroadcastPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "weapon_types"));

        public static final StreamCodec<RegistryFriendlyByteBuf, MappingsBroadcastPayload> STREAM_CODEC = ByteBufCodecs
                .map(IdentityHashMap<Item, ResourceKey<WeaponCapability>>::new, ByteBufCodecs.registry(Registries.ITEM),
                        WeaponCapability.KEY_STREAM_CODEC)
                .map(MappingsBroadcastPayload::new, MappingsBroadcastPayload::mappings);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
