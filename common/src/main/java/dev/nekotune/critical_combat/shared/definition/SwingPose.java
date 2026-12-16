package dev.nekotune.critical_combat.shared.definition;

import java.util.Locale;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

public enum SwingPose implements StringRepresentable {
    WHACK(false),
    SLASH(false),
    QUICK_SLASH(false),
    TRIDENT(true),
    SPEAR(true),
    HEAVY(true);

    public static final Codec<SwingPose> CODEC = StringRepresentable.fromEnum(SwingPose::values);

    public static final StreamCodec<ByteBuf, SwingPose> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(SwingPose::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO),
            SwingPose::ordinal);

    public final boolean isDurationScaled;

    private SwingPose(final boolean isDurationScaled) {
        this.isDurationScaled = isDurationScaled;
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}