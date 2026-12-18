package dev.nekotune.critical_combat.common.core.extension;

import java.util.HashMap;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.mixin.minecraft.common.ItemStackMixin;
import dev.nekotune.critical_combat.common.CCConfig;
import dev.nekotune.critical_combat.common.core.content.AttackType;
import dev.nekotune.critical_combat.common.core.content.registry.tags.CCItemTags;
import dev.nekotune.critical_combat.common.core.extension.player.CCPlayer_;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Extended logic appended to ItemStacks.
 *
 * @see ItemStackMixin
 */
@ParametersAreNonnullByDefault
public final class CCItemStack_ {

    /**
     * Returns the extension associated with the given item stack.
     *
     * @param stack The item stack to get the extension for
     * @return CCItemStack extension for the given item stack
     */
    @SuppressWarnings("unchecked")
    public static CCItemStack_ get(final ItemStack stack) {
        return ((ClassExtensionMixin<CCItemStack_>) (Object) stack).critical_combat$getExtension();
    }
    
    /**
     * Checks if two items are the same, ignoring durability.
     * 
     * @param a Item 1
     * @param b Item 2
     * @return Whether both items are the same item ignoring durability
     */
    public static boolean sameItemIgnoreDurability(final ItemStack a, final ItemStack b) {
        if (!ItemStack.isSameItem(a, b))
            return false;
        final ItemStack a2 = a.copy(), b2 = b.copy();
        a2.remove(DataComponents.DAMAGE);
        b2.remove(DataComponents.DAMAGE);
        return ItemStack.matches(a2, b2);
    }

    public final ItemStack stack;
    private @Nullable ItemAttributeModifiers cachedModifiers = null;
    private HashMap<Holder<Attribute>, Double> cachedAttributes = new HashMap<>();

    public CCItemStack_(final ItemStack stack) {
        this.stack = stack;
    }

    private double calculateAttributeValue(final Holder<Attribute> attribute) {
        final AttributeInstance instance = new AttributeInstance(attribute, $ -> {
        });
        this.stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .forEach(EquipmentSlot.MAINHAND, (other, modifier) -> {
                    if (other.value() == attribute.value())
                        instance.addOrUpdateTransientModifier(modifier);
                });
        return instance.getValue();
    }

    /**
     * Calculates the value of the given attribute on this item stack.
     * 
     * @param attribute The attribute to calculate the value for
     * @return The value of the attribute
     * @implNote The calculated value is cached until the attribute modifiers change.
     */
    public double getAttributeValue(final Holder<Attribute> attribute) {
        final ItemAttributeModifiers modifiers = this.stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,
                ItemAttributeModifiers.EMPTY);
        if (modifiers != this.cachedModifiers) {
            this.cachedModifiers = modifiers;
            this.cachedAttributes.clear();
        }
        return this.cachedAttributes.computeIfAbsent(attribute, this::calculateAttributeValue);
    }

    /**
     * @return True if the item is two-handed, false if it is one-handed.
     */
    public boolean isTwoHanded() {
        final double attackSpeed = this.getAttributeValue(Attributes.ATTACK_SPEED);
        return this.stack.is(CCItemTags.TWO_HANDED)
                || attackSpeed <= CCConfig.TWO_HANDED_SPEED.get();
    }

    /**
     * @see ItemStackMixin#critical_combat$hookHurtAndBreak
     */
    public void hurtAndBreak(final int damage, final LivingEntity entity, final EquipmentSlot slot,
            final @Nullable Player attacker, final CallbackInfo ci) {

        // Cancel durability loss if combat wear is on cooldown
        if (attacker != null && damage > 0 && this.stack.isDamageableItem()) {
            final CCPlayer_ ccplayer = CCPlayer_.get(attacker);
            if (ccplayer.shouldApplyCombatWear()) {
                final double baseCooldownSecs = CCConfig.COMBAT_WEAR_COOLDOWN.get();
                final double attackSpeed = attacker.getAttributeValue(Attributes.ATTACK_SPEED);
                double cooldownSecs = baseCooldownSecs / 2D;
                cooldownSecs = Math.min(baseCooldownSecs, cooldownSecs * attackSpeed);
                int cooldownTicks = (int) Math.round(SharedConstants.TICKS_PER_SECOND * cooldownSecs);
                final CCItem_ ccitem = CCItem_.get(this.stack.getItem());
                if (!ccitem.isAttackType(AttackType.SPAM)) {
                    cooldownTicks /= 2;
                }
                ccplayer.setCombatWearCooldown(cooldownTicks);
            } else {
                ci.cancel();
            }
        }
    }
}
