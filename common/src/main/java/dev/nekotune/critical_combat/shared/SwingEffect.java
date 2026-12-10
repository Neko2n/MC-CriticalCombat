package dev.nekotune.critical_combat.shared;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import dev.nekotune.critical_combat.CCConfig;
import dev.nekotune.critical_combat.CriticalCombat;
import dev.nekotune.critical_combat.client.ClientNetworkHandler;
import dev.nekotune.critical_combat.platform.Platform;
import dev.nekotune.critical_combat.server.ServerNetworkHandler;
import dev.nekotune.critical_combat.shared.definition.SlashParticleOptions;
import dev.nekotune.critical_combat.shared.extensions.CCPlayer_;
import dev.nekotune.critical_combat.shared.registry.CCParticleTypes;
import dev.nekotune.critical_combat.shared.registry.CCSoundEvents;
import dev.nekotune.critical_combat.util.Effect;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@ParametersAreNonnullByDefault
public enum SwingEffect {
    BASIC(new Effect<>(
            null,
            new Effect.Sound(
                    CCSoundEvents.BASIC_ATTACK,
                    0.25f,
                    0.8f,
                    0.1f))),
    BLADE(new Effect<>(
            new Effect.Particle<>(
                    CCParticleTypes.BLADE_SWING,
                    (options, random) -> new SlashParticleOptions(
                            options.type(),
                            options.followEntityId(),
                            options.flipped(),
                            options.yaw(),
                            options.pitch() - 10f,
                            options.roll(),
                            options.scale(),
                            options.offset())),
            new Effect.Sound(
                    CCSoundEvents.BLADE_ATTACK,
                    0.25f,
                    1f,
                    0.1f))),
    LIGHT(new Effect<>(
            new Effect.Particle<>(
                    CCParticleTypes.LIGHT_SWING,
                    (options, random) -> new SlashParticleOptions(
                            options.type(),
                            options.followEntityId(),
                            options.flipped(),
                            options.yaw(),
                            options.pitch() - 10f,
                            options.roll() + (float) random.triangle(0D, 10D),
                            options.scale(),
                            options.offset().add(
                                    new Vec3(0f, 0f, -0.1f)))),
            new Effect.Sound(
                    CCSoundEvents.LIGHT_ATTACK,
                    0.25f,
                    1.4f,
                    0.1f))),
    POLEARM(new Effect<>(
            new Effect.Particle<>(
                    CCParticleTypes.POLEARM_SWING,
                    (options, random) -> {
                        final float f = (options.flipped() ? -1f : 1f);
                        return new SlashParticleOptions(
                                options.type(),
                                options.followEntityId(),
                                options.flipped(),
                                options.yaw() - 8f * f,
                                options.pitch() + 2f,
                                options.roll() - 80f * f,
                                options.scale(),
                                options.offset().add(
                                        new Vec3(-0.3f * f, 0.1f, 0f)));
                    }),
            new Effect.Sound(
                    CCSoundEvents.POLEARM_ATTACK,
                    1f,
                    1f,
                    0.1f))),
    HEAVY(new Effect<>(
            null,
            new Effect.Sound(
                    CCSoundEvents.HEAVY_ATTACK,
                    0.25f,
                    0.8f,
                    0.1f)));

    public static final StreamCodec<ByteBuf, SwingEffect> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(SwingEffect::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO),
            SwingEffect::ordinal);

    private final Effect<SlashParticleOptions> effect;

    private SwingEffect(final Effect<SlashParticleOptions> effect) {
        this.effect = effect;
    }

    /**
     * Plays swinging particles and sounds in front of the given entity.
     * 
     * @param entity The entity to play the effects at
     */
    public void play(final Entity entity) {
        final Level level = entity.level();

        // On the server, just replicate to clients
        if (level instanceof ServerLevel) {
            final var broadcast = new SwingFXBroadcastPayload(entity.getId(), this);
            Platform.get().network().sendToClientsTrackingEntity(entity, broadcast);
            return;
        }

        @Nullable
        Player player = null;
        boolean flipped = false;
        if (entity instanceof final Player p) {
            player = p;
            flipped = CCPlayer_.get(p).slashTracker.isSlashFlipped();
            if (p.getMainArm() == HumanoidArm.LEFT)
                flipped = !flipped;
        }

        final Vec3 offset = new Vec3(0D, -0.4D, 1.5D);
        final Vec3 position = entity.getEyePosition().add(offset
                .xRot(-entity.getXRot() * Mth.DEG_TO_RAD)
                .yRot(-entity.getYRot() * Mth.DEG_TO_RAD));

        final @Nullable Effect.Particle<SlashParticleOptions> particle = this.effect.getParticle();
        if (particle != null && CCConfig.SWING_PARTICLES.get()) {
            final float yaw = entity.getYRot();
            final float pitch = entity.getXRot();
            final var particleOptions = new SlashParticleOptions(particle.particleType().get(),
                    entity.getId(), flipped, yaw, pitch, 0f, 2f, offset);
            particle.spawn(level, particleOptions, position, Vec3.ZERO);
        }

        final @Nullable Effect.Sound sound = effect.getSound();
        if (sound != null && CCConfig.SWING_SOUNDS.get()) {
            sound.play(level, player, position, entity.getSoundSource());
        }
    }

    /**
     * @see ServerNetworkHandler
     */
    public static record SwingFXPayload() implements CustomPacketPayload {
        private static final SwingFXPayload INSTANCE = new SwingFXPayload();
        public static final Type<SwingFXPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "swing_fx"));
        public static final StreamCodec<ByteBuf, SwingFXPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<SwingFXPayload> type() {
            return TYPE;
        }
    }

    /**
     * @see ClientNetworkHandler
     */
    public static record SwingFXBroadcastPayload(int entityId, SwingEffect swingEffect)
            implements CustomPacketPayload {
        public static final Type<SwingFXBroadcastPayload> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "swing_fx_broadcast"));
        public static final StreamCodec<ByteBuf, SwingFXBroadcastPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SwingFXBroadcastPayload::entityId,
                SwingEffect.STREAM_CODEC, SwingFXBroadcastPayload::swingEffect,
                SwingFXBroadcastPayload::new);

        @Override
        public Type<SwingFXBroadcastPayload> type() {
            return TYPE;
        }
    }
}
