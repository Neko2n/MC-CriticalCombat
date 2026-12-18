package dev.nekotune.critical_combat.common.core.definition;

import javax.annotation.ParametersAreNonnullByDefault;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.nekotune.critical_combat.client.definition.SlashParticle;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

/**
 * @see SlashParticle
 */
@ParametersAreNonnullByDefault
public record SlashParticleOptions(ParticleType<SlashParticleOptions> type,
        int followEntityId, boolean flipped, float yaw, float pitch, float roll, float scale, Vec3 offset)
        implements ParticleOptions {

    public static final int NO_ENTITY = -1;

    public static MapCodec<SlashParticleOptions> codec(final ParticleType<SlashParticleOptions> type) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.optionalFieldOf("followEntityId", NO_ENTITY).forGetter(SlashParticleOptions::followEntityId),
                Codec.BOOL.fieldOf("flipped").forGetter(SlashParticleOptions::flipped),
                Codec.FLOAT.fieldOf("yaw").forGetter(SlashParticleOptions::yaw),
                Codec.FLOAT.fieldOf("pitch").forGetter(SlashParticleOptions::pitch),
                Codec.FLOAT.fieldOf("roll").forGetter(SlashParticleOptions::roll),
                Codec.FLOAT.fieldOf("scale").forGetter(SlashParticleOptions::scale),
                Vec3.CODEC.optionalFieldOf("offset", Vec3.ZERO).forGetter(SlashParticleOptions::offset))
                .apply(instance, (followEntityId, flipped, yaw, pitch, roll, scale, offset) -> new SlashParticleOptions(
                        type, followEntityId, flipped, yaw, pitch, roll, scale, offset)));
    }

    public static StreamCodec<ByteBuf, SlashParticleOptions> streamCodec(
            final ParticleType<SlashParticleOptions> type) {
        return new StreamCodec<>() {
            
            @Override
            public SlashParticleOptions decode(final ByteBuf buf) {
                return new SlashParticleOptions(type,
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.BOOL.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        new Vec3(ByteBufCodecs.VECTOR3F.decode(buf)));
            }

            @Override
            public void encode(final ByteBuf buf, final SlashParticleOptions options) {
                ByteBufCodecs.VAR_INT.encode(buf, options.followEntityId());
                ByteBufCodecs.BOOL.encode(buf, options.flipped());
                ByteBufCodecs.FLOAT.encode(buf, options.yaw());
                ByteBufCodecs.FLOAT.encode(buf, options.pitch());
                ByteBufCodecs.FLOAT.encode(buf, options.roll());
                ByteBufCodecs.FLOAT.encode(buf, options.scale());
                ByteBufCodecs.VECTOR3F.encode(buf, options.offset().toVector3f());
            }
        };
    }

    @Override
    public ParticleType<SlashParticleOptions> getType() {
        return this.type;
    }

    public static final class Type extends ParticleType<SlashParticleOptions> {
        private final MapCodec<SlashParticleOptions> codec = SlashParticleOptions.codec(this);
        private final StreamCodec<ByteBuf, SlashParticleOptions> streamCodec = SlashParticleOptions.streamCodec(this);

        public Type() {
            super(false);
        }

        @Override
        public MapCodec<SlashParticleOptions> codec() {
            return this.codec;
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, SlashParticleOptions> streamCodec() {
            return this.streamCodec;
        }
    }
}
