package dev.nekotune.critical_combat.shared.extensions.player;

import javax.annotation.Nullable;

import dev.nekotune.critical_combat.CriticalCombat;
import dev.nekotune.critical_combat.client.ClientNetworkHandler;
import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.server.ServerNetworkHandler;
import dev.nekotune.critical_combat.shared.definition.WeaponCapability;
import dev.nekotune.critical_combat.shared.extensions.CCItem_;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

public final class PlayerHand {

    private final CCPlayer_ ccplayer;
    private final InteractionHand hand;
    private float attackStrengthDelay = 0f;
    private int equipTicker = 0;
    private ItemStack lastHeldItem = ItemStack.EMPTY;
    private @Nullable Swing activeSwing = null;
    private int swingFXCooldownTicks = 0;

    public PlayerHand(final CCPlayer_ ccplayer, final InteractionHand hand) {
        this.ccplayer = ccplayer;
        this.hand = hand;
    }

    /**
     * @see CCPlayer_#tick
     */
    public void tick() {
        this.equipTicker++;
        final ItemStack heldItem = this.ccplayer.player.getItemInHand(this.hand);
        if (!PlayerHand.sameItemIgnoreDurability(heldItem, this.lastHeldItem)) {
            this.equipTicker = 0;
            this.lastHeldItem = heldItem;
        }
        this.attackStrengthDelay = this.ccplayer.player.getCurrentItemAttackStrengthDelay();

        final @Nullable Swing swing = this.getActiveSwing();
        if (swing != null) {
            swing.tick();
            if (swing.getProgress(0f) >= 1f) {
                this.activeSwing = null;
            }
        }

        this.swingFXCooldownTicks = Math.max(this.swingFXCooldownTicks - 1, 0);
    }

    /**
     * @return The progress of equipping a new item, in the range of 0-1.
     */
    public float getEquipProgress(final float adjustTicks) {
        return Mth.clamp(((float) this.equipTicker + adjustTicks) / this.attackStrengthDelay, 0.0f, 1.0f);
    }

    protected static boolean sameItemIgnoreDurability(final ItemStack a, final ItemStack b) {
        if (!ItemStack.isSameItem(a, b))
            return false;
        final ItemStack a2 = a.copy(), b2 = b.copy();
        a2.remove(DataComponents.DAMAGE);
        b2.remove(DataComponents.DAMAGE);
        return ItemStack.matches(a2, b2);
    }

    /**
     * Tries to swing the hand at the given target.
     * 
     * @param swingType The type of swing / what's being swung at
     * @return True if the swing succeeded, false if it failed.
     */
    public boolean trySwing(final HitResult.Type swingType) {
        if (this.getActiveSwing() != null)
            return false;
        final ItemStack heldItem = this.ccplayer.player.getItemInHand(this.hand);
        final CCItem_ ccitem = CCItem_.get(heldItem.getItem());
        final @Nullable WeaponCapability heldWeapon = ccitem.asWeapon();
        if (this.hand == InteractionHand.OFF_HAND) {
            if (!ccplayer.isOffhandEnabled())
                return false;
            if (heldWeapon == null || !heldWeapon.canOffhand())
                return false;
            final @Nullable PlayerHand.Swing mainhandSwing = this.ccplayer.mainhand.getActiveSwing();
            if (mainhandSwing == null || mainhandSwing.getProgress(0f) < 0.5f)
                return false;
        }
        this.swing(swingType);
        return true;
    }

    private void swing(final HitResult.Type swingType) {
        final Player player = this.ccplayer.player;
        final float attackStrengthDelay = player.getCurrentItemAttackStrengthDelay();
        final ItemStack swingItem = player.getItemInHand(this.hand);
        this.activeSwing = new Swing(swingItem, this.hand, swingType, attackStrengthDelay);

        final boolean isOffhand = this.hand == InteractionHand.OFF_HAND;
        if (player.isLocalPlayer()) {
            Platform.get().network().sendToServer(
                    new SwingPayload(isOffhand, swingType));
        } else if (!player.level().isClientSide()) {
            Platform.get().network().sendToClientsTrackingEntity(player,
                    new SwingBroadcastPayload(player.getId(), isOffhand, swingType));
        }

        final ItemStack heldItem = player.getItemInHand(this.hand);
        final CCItem_ ccitem = CCItem_.get(heldItem.getItem());
        final @Nullable WeaponCapability heldWeapon = ccitem.asWeapon();
        if (heldWeapon != null
                // && swingType != HitResult.Type.BLOCK
                && this.swingFXCooldownTicks == 0) {
            heldWeapon.effects().swing().ifPresent(swingEffect -> swingEffect.play(player));
            final boolean isLocalClient = player.isLocalPlayer() && player.level().isClientSide();
            this.swingFXCooldownTicks = isLocalClient ? 1 : 4;
        }
    }

    /**
     * Gets the currently active swing for this hand.
     * 
     * @return The active swing, or null if the hand is not swinging.
     */
    public @Nullable Swing getActiveSwing() {
        return this.activeSwing;
    }

    public final class Swing {

        final ItemStack swingItem;
        final InteractionHand hand;
        public final HitResult.Type swingType;
        public final float duration;
        private int ticks = 0;

        protected Swing(final ItemStack swingItem, final InteractionHand hand,
                final HitResult.Type swingType, final float duration) {
            this.swingItem = swingItem;
            this.hand = hand;
            this.swingType = swingType;
            this.duration = duration;
        }

        protected void tick() {
            this.ticks++;
        }

        public float getProgress(final float partialTicks) {
            return Math.min(1f, (this.ticks + partialTicks) / this.duration);
        }
    }

    /**
     * @see ServerNetworkHandler
     */
    public static record SwingPayload(
            boolean offhand,
            HitResult.Type swingType) implements CustomPacketPayload {

        public static final Type<SwingPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "swing"));

        public static final StreamCodec<ByteBuf, HitResult.Type> TARGET_CODEC = ByteBufCodecs.idMapper(
                ByIdMap.continuous(HitResult.Type::ordinal, HitResult.Type.values(), ByIdMap.OutOfBoundsStrategy.ZERO),
                HitResult.Type::ordinal);

        public static final StreamCodec<ByteBuf, SwingPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, SwingPayload::offhand,
                TARGET_CODEC, SwingPayload::swingType,
                SwingPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * @see ClientNetworkHandler
     */
    public static record SwingBroadcastPayload(
            int entityId,
            boolean offhand,
            HitResult.Type swingType) implements CustomPacketPayload {

        public static final Type<SwingBroadcastPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "swing_broadcast"));

        public static final StreamCodec<ByteBuf, SwingBroadcastPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SwingBroadcastPayload::entityId,
                ByteBufCodecs.BOOL, SwingBroadcastPayload::offhand,
                SwingPayload.TARGET_CODEC, SwingBroadcastPayload::swingType,
                SwingBroadcastPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}