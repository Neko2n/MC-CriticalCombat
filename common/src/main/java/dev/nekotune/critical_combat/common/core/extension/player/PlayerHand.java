package dev.nekotune.critical_combat.common.core.extension.player;

import javax.annotation.Nullable;

import dev.nekotune.critical_combat.client.ClientNetworkHandler;
import dev.nekotune.critical_combat.client.model.CCItemInHandRenderer_;
import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.common.core.content.AttackType;
import dev.nekotune.critical_combat.common.core.definition.WeaponCapability;
import dev.nekotune.critical_combat.common.core.extension.CCItemStack_;
import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import dev.nekotune.critical_combat.common.server.ServerNetworkHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;

public final class PlayerHand {

    public final CCPlayer_ ccplayer;
    public final InteractionHand interactionHand;
    private int equipTicker = 0;
    private float attackRecovery = 1f;
    private ItemStack lastHeldItem = ItemStack.EMPTY;
    private @Nullable Swing activeSwing = null;
    private ItemStack lastSwingItem = ItemStack.EMPTY;
    private int ticksSinceLastSwing = 0;
    private boolean lastSwingWasFlipped = false;
    private int swingFXCooldownTicks = 0;

    public PlayerHand(final CCPlayer_ ccplayer, final InteractionHand hand) {
        this.ccplayer = ccplayer;
        this.interactionHand = hand;
    }

    /**
     * @see CCPlayer_#tick
     */
    public void tick() {
        this.equipTicker++;
        final ItemStack heldItem = this.getItemInHand();
        if (!CCItemStack_.sameItemIgnoreDurability(heldItem, this.lastHeldItem)) {
            this.equipTicker = 0;
            this.attackRecovery = 1f;
            this.lastHeldItem = heldItem;
        } else {
            this.attackRecovery = this.getAttackRecovery(1f);
        }

        final @Nullable Swing swing = this.getActiveSwing();
        if (swing != null) {
            swing.tick();
            if (swing.getProgress(0f) >= 1f) {
                this.activeSwing = null;
            }
        }

        this.ticksSinceLastSwing++;
        this.swingFXCooldownTicks = Math.max(this.swingFXCooldownTicks - 1, 0);
    }

    public boolean isOffhand() {
        return this.interactionHand == InteractionHand.OFF_HAND;
    }

    /**
     * @return The item the player is currently holding in this hand
     */
    public ItemStack getItemInHand() {
        return this.ccplayer.player.getItemInHand(this.interactionHand);
    }

    /**
     * @return The attack strength delay of the currently held item, in partial
     *         ticks.
     */
    public float getCurrentItemAttackStrengthDelay() {
        final ItemStack heldItem = this.ccplayer.player.getItemInHand(this.interactionHand);
        if (CCItem_.get(heldItem.getItem()).isAttackType(AttackType.SPAM))
            return Float.MIN_NORMAL;
        return (float) (1f / this.getAttributeValue(Attributes.ATTACK_SPEED) * 20f);
    }

    /**
     * Gets the current value of the given attribute for this hand.
     *
     * @param attribute The attribute to read
     * @return The attribute's value, or 0 if the player doesn't have the attribute
     * @implNote Includes modifiers from other sources, like status effects and
     *           armor.
     */
    public double getAttributeValue(final Holder<Attribute> attribute) {
        final Player player = this.ccplayer.player;
        if (this.interactionHand == InteractionHand.MAIN_HAND)
            return player.getAttributeValue(attribute);

        final @Nullable AttributeInstance instance = player.getAttributes().getInstance(attribute);
        if (instance == null)
            return 0D;
        final AttributeInstance copy = new AttributeInstance(attribute, $ -> {
        });
        copy.replaceFrom(instance);
        player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (other, modifier) -> {
            if (other.value() == attribute.value())
                copy.removeModifier(modifier.id());
        });
        player.getItemInHand(this.interactionHand).forEachModifier(EquipmentSlot.MAINHAND, (other, modifier) -> {
            if (other.value() == attribute.value()) {
                copy.removeModifier(modifier.id());
                copy.addTransientModifier(modifier);
            }
        });
        return copy.getValue();
    }

    /**
     * @return The progress of recovering from a non-mining swing,
     *         in the range of 0-1.
     */
    public float getAttackRecovery(final float adjustTicks) {
        final float delta = adjustTicks / this.getCurrentItemAttackStrengthDelay();
        return Math.clamp(this.attackRecovery + delta, 0f, 1f);
    }

    /**
     * @return The progress of equipping a new item, in the range of 0-1.
     */
    public float getEquipProgress(final float adjustTicks) {
        final float d = this.getCurrentItemAttackStrengthDelay();
        return Mth.clamp(((float) this.equipTicker + adjustTicks) / d, 0.0f, 1.0f);
    }

    /**
     * @return Whether the hand has recovered from an attack.
     */
    public boolean isAttackRecovered() {
        final float leniency = this.ccplayer.player.level().isClientSide()
                ? 0f
                : CCConfig.NETWORK_LENIENCY.get().floatValue();
        return CCConfig.CAN_ATTACK_ON_COOLDOWN.get()
                || this.getAttackRecovery(leniency) >= 0.8f;
    }

    public void onAttack(final Entity target) {
        final CCPlayer_ ccplayer = this.ccplayer;
        final Player player = ccplayer.player;

        if (target instanceof LivingEntity) {
            final CCItem_ ccitem = CCItem_.get(player.getWeaponItem().getItem());
            final @Nullable WeaponCapability heldWeapon = ccitem
                    .asWeapon();
            if (heldWeapon != null) {

                // Accrue heat when attacking mobs with LIGHT-weapons
                if (heldWeapon.attackType() == AttackType.SPAM) {
                    float heatGain = CCConfig.HEAT_PER_HIT.get().floatValue();
                    if (heldWeapon.attackType().shouldCrit(player, target))
                        heatGain *= 2f;
                    this.ccplayer.attackHeat.add(heatGain);
                }

                // Play weapon-specific hit effects
                heldWeapon.effects().hit().ifPresent(hitEffect -> hitEffect.play(player, target));
            }
        }
    }

    /**
     * Checks if the hand can swing.
     * 
     * @param swingType The type of swing / what's being swung at
     * @return Whether the hand can swing
     */
    public boolean canSwing(final Swing.Type swingType) {
        if (swingType == Swing.Type.ATTACK) {
            if (!this.isOffhand()
                    && this.ccplayer.attackCharge.canCharge()
                    && this.ccplayer.attackCharge.get(0f) < 0.8f)
                return false;
            if (!this.isAttackRecovered())
                return false;
            final float leniency = this.ccplayer.player.level().isClientSide()
                    ? 0f
                    : CCConfig.NETWORK_LENIENCY.get().floatValue();
            if (this.getEquipProgress(leniency) <= 0.8f)
                return false;
        }

        final ItemStack heldItem = this.getItemInHand();
        final CCItem_ ccitem = CCItem_.get(heldItem.getItem());
        final @Nullable WeaponCapability heldWeapon = ccitem.asWeapon();

        final boolean isSpamAttack = heldWeapon != null
                && heldWeapon.attackType() == AttackType.SPAM
                && swingType == Swing.Type.ATTACK;

        final @Nullable Swing active = this.getActiveSwing();
        if (active != null && !isSpamAttack) {
            if (this.ccplayer.isDualWielding()
                    || active.getProgress(1f) < 0.5f)
                return false;
        }

        if (this.isOffhand()) {
            if (!this.ccplayer.isOffhandEnabled())
                return false;
            if (heldWeapon == null || !heldWeapon.canOffhand())
                return false;
            if (swingType != Swing.Type.ATTACK)
                return false;
            final float leniency = this.ccplayer.player.level().isClientSide()
                    ? 0f
                    : CCConfig.NETWORK_LENIENCY.get().floatValue();
            if (this.ccplayer.mainhand.getAttackRecovery(leniency) < 0.6f)
                return false;
        }

        return true;
    }

    /**
     * Tries to swing the hand at the given target.
     * 
     * @param swingType The type of swing / what's being swung at
     * @return True if the swing succeeded, false if it failed.
     */
    public boolean trySwing(final Swing.Type swingType) {
        if (!this.canSwing(swingType))
            return false;
        this.swing(swingType);
        return true;
    }

    private void swing(final Swing.Type swingType) {
        final Player player = this.ccplayer.player;

        final ItemStack swingItem = player.getItemInHand(this.interactionHand);
        final boolean isDualWielding = this.ccplayer.isDualWielding();
        final boolean isFlippedDirection;
        if (isDualWielding && this.isOffhand()) {
            isFlippedDirection = true;
        } else {
            final boolean isSameItem = CCItemStack_
                    .sameItemIgnoreDurability(this.lastSwingItem, swingItem);
            final boolean isSameHand = this.ccplayer.lastSwingHand() == this.interactionHand;
            final boolean isSpamWeapon = CCItem_.get(swingItem.getItem())
                    .isAttackType(AttackType.SPAM);
            isFlippedDirection = this.ticksSinceLastSwing <= 5
                    && isSpamWeapon
                    && !this.lastSwingWasFlipped
                    && isSameItem
                    && isSameHand;
        }

        float duration = 6f;
        final @Nullable WeaponCapability weapon = CCItem_.get(swingItem.getItem()).asWeapon();
        if (weapon != null && weapon.pose().isDurationScaled)
            duration = this.getCurrentItemAttackStrengthDelay();
        this.activeSwing = new Swing(swingItem, this.interactionHand, swingType, duration, this.activeSwing);

        if (swingType == Swing.Type.ATTACK) {
            this.ccplayer.startAttack(this, this.getAttackRecovery(0.5f));
            this.attackRecovery = 0f;
        }

        final boolean isOffhand = this.interactionHand == InteractionHand.OFF_HAND;
        if (player.isLocalPlayer()) {
            Platform.get().network().sendToServer(
                    new SwingPayload(isOffhand, swingType));
        } else if (!player.level().isClientSide()) {
            Platform.get().network().sendToClientsTrackingEntity(player,
                    new SwingBroadcastPayload(player.getId(), isOffhand, swingType));
        }

        final ItemStack heldItem = player.getItemInHand(this.interactionHand);
        final CCItem_ ccitem = CCItem_.get(heldItem.getItem());
        final @Nullable WeaponCapability heldWeapon = ccitem.asWeapon();
        if (heldWeapon != null
                && swingType == Swing.Type.ATTACK
                && this.swingFXCooldownTicks == 0) {
            heldWeapon.effects().swing()
                    .ifPresent(swingEffect -> swingEffect.play(player, isFlippedDirection));
            final boolean isLocalClient = player.isLocalPlayer() && player.level().isClientSide();
            this.swingFXCooldownTicks = isLocalClient ? 1 : 4;
        }

        this.lastSwingItem = swingItem;
        this.lastSwingWasFlipped = isFlippedDirection;
        this.ticksSinceLastSwing = 0;
        this.ccplayer.setLastSwingHand(this.interactionHand);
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
        public final Swing.Type swingType;
        public final float duration;
        private final @Nullable Swing interrupted;
        private int ticks = -2;

        protected Swing(final ItemStack swingItem, final InteractionHand hand,
                final Swing.Type swingType, final float duration,
                final @Nullable Swing interrupted) {
            this.swingItem = swingItem;
            this.hand = hand;
            this.swingType = swingType;
            this.duration = duration;
            this.interrupted = interrupted;
        }

        protected void tick() {
            this.ticks++;
        }

        /**
         * Gets the current progress of the swing.
         * 
         * @param partialTicks Offset in partial ticks to read the progress at
         * @return The progress value of the swing, in the range of [0, 1)
         */
        public float getProgress(final float partialTicks) {
            return Mth.clamp((this.ticks + partialTicks) / this.duration, 0f, 1f);
        }

        /**
         * Gets the current progress of the swing animation.
         * 
         * @param partialTicks Offset in partial ticks to read the progress at
         * @return The progress value of the swing animation, in the range of [0, 1)
         * @see CCItemInHandRenderer_
         * @implNote Accounts for interrupted swings, lerping between them
         */
        public float getAnimationProgress(final float partialTicks) {
            final float interruptedProgress = interrupted == null
                    ? 0f
                    : interrupted.getProgress(1f);
            if (this.ticks < 0 && interruptedProgress > 0f)
                return Mth.lerp(partialTicks, interruptedProgress, 1f);
            return this.getProgress(partialTicks);
        }

        public static enum Type {
            ATTACK,
            DIG;

            public static final StreamCodec<ByteBuf, Swing.Type> CODEC = ByteBufCodecs.idMapper(
                    ByIdMap.continuous(Swing.Type::ordinal, Swing.Type.values(),
                            ByIdMap.OutOfBoundsStrategy.ZERO),
                    Swing.Type::ordinal);

            public static Swing.Type fromHitResult(final HitResult.Type hitType) {
                return switch (hitType) {
                    case BLOCK -> Swing.Type.DIG;
                    case ENTITY, MISS -> Swing.Type.ATTACK;
                };
            }
        }
    }

    /**
     * @see ServerNetworkHandler
     */
    public static record SwingPayload(
            boolean offhand,
            Swing.Type swingType) implements CustomPacketPayload {

        public static final Type<SwingPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "swing"));

        public static final StreamCodec<ByteBuf, Swing.Type> TARGET_CODEC = ByteBufCodecs.idMapper(
                ByIdMap.continuous(Swing.Type::ordinal, Swing.Type.values(), ByIdMap.OutOfBoundsStrategy.ZERO),
                Swing.Type::ordinal);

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
            Swing.Type swingType) implements CustomPacketPayload {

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