package dev.nekotune.critical_combat.common.core.extension.player;

import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.common.core.content.AttackType;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import dev.nekotune.critical_combat.common.server.ServerNetworkHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * Tracks the player's charge state for charged attacks.
 */
public final class AttackChargeTracker {

    private final CCPlayer_ ccplayer;
    private final EntityDataAccessor<Boolean> isChargingAccessor;
    private boolean isChargingClientTracker = false;
    private float charge = 0f;

    public AttackChargeTracker(final CCPlayer_ ccplayer,
            final EntityDataAccessor<Boolean> isChargingAccessor) {
        this.ccplayer = ccplayer;
        this.isChargingAccessor = isChargingAccessor;
    }

    /**
     * @return Whether the player is currently charging up an attack.
     */
    public boolean isCharging() {
        final Player player = this.ccplayer.player;
        if (player.isLocalPlayer())
            return this.isChargingClientTracker;
        return player.getEntityData().get(this.isChargingAccessor);
    }

    /**
     * Gets the player's current attack charge progress.
     * 
     * @param partialTicks Offset in ticks to check the player's charge progress at.
     * @return Charge value between [0, 2]. 0 = no charge, 1 = full charge,
     *         2 = full overcharge.
     */
    public float get(final float partialTicks) {
        if (partialTicks == 0f)
            return this.charge;
        final float attackStrengthDelay = this.ccplayer.player.getCurrentItemAttackStrengthDelay();
        final float delta = 2f * partialTicks / attackStrengthDelay;
        final float unclamped;
        if (this.isCharging()) {
            final float addedCharge = Math.max(0f, Math.min(1f, this.charge + delta) - this.charge);
            final float addedOvercharge = 0.5f * (delta - addedCharge);
            unclamped = this.charge + addedCharge + addedOvercharge;
        } else {
            unclamped = this.charge - delta / 2f - delta * 2f * Mth.sqrt(Mth.sqrt(this.charge));
        }
        return Mth.clamp(unclamped, 0f, 2f);
    }

    /**
     * @return Whether releasing charge would result in swinging the weapon.
     * @implNote Gives a slight buffer around full charge to account for
     *           network jitter.
     */
    public boolean shouldSwing() {
        return this.get(0f) >= 0.95f;
    }

    /**
     * @return Whether releasing charge would result in a critical hit.
     * @implNote Gives a slight buffer around full overcharge to account for
     *           network jitter.
     */
    public boolean shouldCrit() {
        return this.get(0f) >= 1.95f;
    }

    /**
     * Sets the player's charging state to true.
     * 
     * @implNote Does nothing if the player is already charging an attack.
     */
    public void start() {
        if (ccplayer.attackCharge.isCharging())
            return;
        final Player player = this.ccplayer.player;
        if (player.isLocalPlayer()) {
            Platform.get().network().sendToServer(new StartChargingPayload());
            this.isChargingClientTracker = true;
        } else if (!player.level().isClientSide) {
            player.getEntityData().set(this.isChargingAccessor, true);
        }
    }

    /**
     * Sets the player's charging state to false.
     * 
     * @implNote Does nothing if the player isn't charging an attack.
     */
    public void stop() {
        if (!ccplayer.attackCharge.isCharging())
            return;
        final Player player = this.ccplayer.player;
        if (player.isLocalPlayer()) {
            Platform.get().network().sendToServer(new StopChargingPayload());
            this.isChargingClientTracker = false;
        } else if (!player.level().isClientSide()) {
            player.getEntityData().set(this.isChargingAccessor, false);
        }
    }

    /**
     * @return True if the player is able to charge up their attack.
     */
    public boolean canCharge() {
        final Player player = this.ccplayer.player;
        final CCItem_ ccitem = CCItem_.get(player.getMainHandItem().getItem());
        final float leniency = player.level().isClientSide()
                ? 0f
                : CCConfig.NETWORK_LENIENCY.get().floatValue();
        return ccitem.isAttackType(AttackType.CHARGE)
                && !player.isUsingItem()
                && player.isAlive()
                && (this.ccplayer.mainhand.getEquipProgress(leniency) >= 0.8f
                        || CCConfig.CHARGE_DURING_EQUIP.get());
    }

    /**
     * @see CCPlayer_#tick
     */
    public void tick() {
        final boolean canCharge = this.canCharge();
        if (!canCharge && this.isCharging())
            this.stop();
        this.charge = canCharge ? this.get(1f) : 0f;
    }

    /**
     * @see ServerNetworkHandler
     */
    public static record StartChargingPayload() implements CustomPacketPayload {
        private static final StartChargingPayload INSTANCE = new StartChargingPayload();
        public static final Type<StartChargingPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "charge_start"));
        public static final StreamCodec<ByteBuf, StartChargingPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<StartChargingPayload> type() {
            return TYPE;
        }
    }

    /**
     * @see ServerNetworkHandler
     */
    public static record StopChargingPayload() implements CustomPacketPayload {
        private static final StopChargingPayload INSTANCE = new StopChargingPayload();
        public static final Type<StopChargingPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "charge_stop"));
        public static final StreamCodec<ByteBuf, StopChargingPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<StopChargingPayload> type() {
            return TYPE;
        }
    }
}