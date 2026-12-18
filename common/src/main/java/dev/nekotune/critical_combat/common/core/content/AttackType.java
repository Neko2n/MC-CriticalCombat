package dev.nekotune.critical_combat.common.core.content;

import java.util.Locale;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import com.mojang.serialization.Codec;

import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

@ParametersAreNonnullByDefault 
public enum AttackType implements StringRepresentable {
    COOLDOWN {
        @Override
        public boolean shouldCrit(final Player player, final Entity target) {
            return CCPlayer_.get(player).attackStrength() > 0.9f
                    && player.fallDistance > 0.0f
                    && !player.onGround()
                    && !player.onClimbable()
                    && !player.isInWater()
                    && !player.hasEffect(MobEffects.BLINDNESS)
                    && !player.isPassenger()
                    && target instanceof LivingEntity;
            // Dropped the "cannot be sprinting" rule
        }
    },
    SPAM {
        @Override
        public boolean shouldCrit(final Player player, final Entity target) {
            final @Nullable AttributeInstance interactRange = player
                    .getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
            if (interactRange == null)
                return false;
            final double range = interactRange.getValue() / 2.0;
            final double dist = target.getBoundingBox().distanceToSqr(player.getEyePosition());
            return !player.hasEffect(MobEffects.BLINDNESS)
                    && !player.isPassenger()
                    && target instanceof LivingEntity
                    && dist <= range * range;
        }
    },
    CHARGE {
        @Override
        public boolean shouldCrit(final Player player, final Entity target) {
            return CCPlayer_.get(player).attackCharge.shouldCrit();
        }
    },
    HOLD {
        @Override
        public boolean shouldCrit(final Player player, final Entity target) {
            return false; // TODO "hold"-type weapons crit logic
        }
    };

    public static final Codec<AttackType> CODEC = StringRepresentable.fromEnum(AttackType::values);

    public static final StreamCodec<ByteBuf, AttackType> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(AttackType::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO),
            AttackType::ordinal);

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public abstract boolean shouldCrit(final Player player, final Entity target);
}
