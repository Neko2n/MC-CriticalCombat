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
import dev.nekotune.critical_combat.shared.WeaponType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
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

    private static volatile Map<Item, WeaponType> weaponTypeMappings = Map.of();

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
    public static void setMappings(final Map<Item, WeaponType> mappings) {
        weaponTypeMappings = Map.copyOf(mappings);
    }

    /**
     * Syncs weapon type mappings data to the client.
     * 
     * @param player The ServerPlayer to sync data to
     * @see CriticalCombatServer#init()
     */
    public static void syncToClient(final ServerPlayer player) {
        final MappingsBroadcastPayload payload = new MappingsBroadcastPayload(new IdentityHashMap<>(weaponTypeMappings));
        Platform.get().network().sendToClient(player, payload);
    }

    public final Item item;

    public CCItem_(final Item item) {
        this.item = item;
    }

    /**
     * @return The item's weapon type, or null if it is not a weapon.
     */
    public @Nullable WeaponType getWeaponType() {
        return weaponTypeMappings.get(this.item);
    }

    /**
     * The payload for replicating WeaponType mappings between the client and the
     * server.
     * 
     * @param mappings Map of item registry IDs to their assigned WeaponTypes
     * @see ClientNetworkHandler
     */
    public static record MappingsBroadcastPayload(IdentityHashMap<Item, WeaponType> mappings)
            implements CustomPacketPayload {

        public static final Type<MappingsBroadcastPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "weapon_types"));

        public static final StreamCodec<RegistryFriendlyByteBuf, MappingsBroadcastPayload> STREAM_CODEC = ByteBufCodecs
                .map(IdentityHashMap<Item, WeaponType>::new, ByteBufCodecs.registry(Registries.ITEM),
                        WeaponType.STREAM_CODEC)
                .map(MappingsBroadcastPayload::new, MappingsBroadcastPayload::mappings);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
