package dev.nekotune.critical_combat.shared;

import javax.annotation.Nullable;

import dev.nekotune.critical_combat.CCConfig;
import dev.nekotune.critical_combat.CriticalCombat;
import dev.nekotune.critical_combat.client.ClientNetworkHandler;
import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.server.ServerNetworkHandler;
import dev.nekotune.critical_combat.shared.definition.SlashParticleOptions;
import dev.nekotune.critical_combat.shared.registry.CCSoundEvents;
import dev.nekotune.critical_combat.util.Effect;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public enum HitEffect {
    LIGHT(new Effect<>(
            null,
            new Effect.Sound(CCSoundEvents.LIGHT_HIT, 0.25f, 1.4f, 0.2f))),
    BLADE(new Effect<>(
            null,
            new Effect.Sound(CCSoundEvents.BLADE_HIT, 0.25f, 1f, 0.1f))),
    POLEARM(new Effect<>(
            null,
            new Effect.Sound(CCSoundEvents.POLEARM_HIT, 1f, 1f, 0.1f)));

    public static final StreamCodec<ByteBuf, HitEffect> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(HitEffect::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO),
            HitEffect::ordinal);

    private final Effect<SlashParticleOptions> effect;

    private HitEffect(final Effect<SlashParticleOptions> effect) {
        this.effect = effect;
    }

    public void play(@Nullable final Player player, final Entity target) {
        final Level level = target.level();

        // On the server, just replicate to clients
        if (level instanceof ServerLevel) {
            final var broadcast = new HitFXBroadcastPayload(target.getId(), this);
            Platform.get().network().sendToClientsTrackingEntity(target, broadcast);
            return;
        }

        final Vec3 position = target.position();

        final @Nullable Effect.Particle<SlashParticleOptions> particle = this.effect.getParticle();
        if (particle != null && CCConfig.HIT_PARTICLES.get()) {
            final var particleOptions = new SlashParticleOptions(particle.particleType().get(),
                    target.getId(), false, 0f, 0f, 0f, 2f, Vec3.ZERO);
            particle.spawn(level, particleOptions, position, Vec3.ZERO);
        }

        final @Nullable Effect.Sound sound = this.effect.getSound();
        if (sound != null && CCConfig.HIT_SOUNDS.get()) {
            sound.play(level, player, position, target.getSoundSource());
        }
    }

    /**
     * @see ServerNetworkHandler
     */
    public static record HitFXPayload(int hitEntityId) implements CustomPacketPayload {
        public static final Type<HitFXPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "hit_fx"));
        public static final StreamCodec<ByteBuf, HitFXPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, HitFXPayload::hitEntityId,
                HitFXPayload::new);

        @Override
        public Type<HitFXPayload> type() {
            return TYPE;
        }
    }

    /**
     * @see ClientNetworkHandler
     */
    public static record HitFXBroadcastPayload(int hitEntityId, HitEffect hitEffect)
            implements CustomPacketPayload {
        public static final Type<HitFXBroadcastPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "hit_fx_broadcast"));
        public static final StreamCodec<ByteBuf, HitFXBroadcastPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, HitFXBroadcastPayload::hitEntityId,
                HitEffect.STREAM_CODEC, HitFXBroadcastPayload::hitEffect,
                HitFXBroadcastPayload::new);

        @Override
        public Type<HitFXBroadcastPayload> type() {
            return TYPE;
        }
    }
}
