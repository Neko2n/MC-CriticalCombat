package dev.nekotune.critical_combat.mixin.minecraft.common;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import dev.nekotune.critical_combat.common.CCConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * Overhauls the weakness and strength effects to be multipliers instead of flat
 * modifiers.
 */
@Mixin(targets = "net.minecraft.world.effect.MobEffect$AttributeTemplate")
public abstract class MobEffectAttributeTemplateMixin {

    @Unique
    private static final ResourceLocation WEAKNESS_ID = ResourceLocation
            .withDefaultNamespace("effect.weakness");

    @Unique
    private static final ResourceLocation STRENGTH_ID = ResourceLocation
            .withDefaultNamespace("effect.strength");

    @ModifyReturnValue(method = "create", at = @At("RETURN"))
    private AttributeModifier critical_combat$overhaulEffects(final AttributeModifier original, final int level) {
        final double amount;
        if (original.id().equals(WEAKNESS_ID) && CCConfig.WEAKNESS_OVERHAUL.get()) {
            amount = Math.pow(0.5D, level + 1) - 1D;
        } else if (original.id().equals(STRENGTH_ID) && CCConfig.STRENGTH_OVERHAUL.get()) {
            amount = 0.5D * (level + 1);
        } else {
            return original;
        }
        return new AttributeModifier(original.id(), amount,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
