package dev.nekotune.critical_combat.common.core.definition;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.nekotune.critical_combat.common.CriticalCombat;
import dev.nekotune.critical_combat.common.core.content.AttackType;
import dev.nekotune.critical_combat.common.core.content.CCRegistries;
import dev.nekotune.critical_combat.common.core.content.SwingPose;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Registry;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

public record WeaponCapability(
        AttackType attackType,
        AttackEffects effects,
        SwingPose pose,
        boolean canBlock,
        boolean canOffhand) {

    public static final ResourceKey<Registry<WeaponCapability>> DYNAMIC_REGISTRY_KEY = ResourceKey
            .createRegistryKey(
                    ResourceLocation.fromNamespaceAndPath(CriticalCombat.MOD_ID, "weapon_type"));

    public static final Codec<WeaponCapability> DIRECT_CODEC = RecordCodecBuilder.create(i -> i.group(
            AttackType.CODEC.fieldOf("attack_type").forGetter(WeaponCapability::attackType),
            AttackEffects.CODEC.optionalFieldOf("effects", AttackEffects.NONE)
                    .forGetter(WeaponCapability::effects),
            SwingPose.CODEC.optionalFieldOf("pose", SwingPose.WHACK)
                    .forGetter(WeaponCapability::pose),
            Codec.BOOL.optionalFieldOf("can_block", false).forGetter(WeaponCapability::canBlock),
            Codec.BOOL.optionalFieldOf("can_offhand", false).forGetter(WeaponCapability::canOffhand))
            .apply(i, WeaponCapability::new));

    public static final Codec<ResourceKey<WeaponCapability>> KEY_CODEC = ResourceKey.codec(DYNAMIC_REGISTRY_KEY);

    public static final StreamCodec<ByteBuf, ResourceKey<WeaponCapability>> KEY_STREAM_CODEC = ResourceKey
            .streamCodec(DYNAMIC_REGISTRY_KEY);

    public record AttackEffects(Optional<SwingEffect> swing, Optional<HitEffect> hit) {

        public static final AttackEffects NONE = new AttackEffects(Optional.empty(), Optional.empty());

        public static final Codec<AttackEffects> CODEC = RecordCodecBuilder.create(i -> i.group(
                CCRegistries.SWING_EFFECTS.byNameCodec().optionalFieldOf("swing")
                        .forGetter(AttackEffects::swing),
                CCRegistries.HIT_EFFECTS.byNameCodec().optionalFieldOf("hit")
                        .forGetter(AttackEffects::hit))
                .apply(i, AttackEffects::new));
    }
}
