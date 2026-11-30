package dev.nekotune.critical_combat.mixin.neoforge;

import javax.annotation.ParametersAreNonnullByDefault;

import org.spongepowered.asm.mixin.Mixin;

import dev.nekotune.critical_combat.shared.WeaponTypes;
import dev.nekotune.critical_combat.shared.WeaponTypes.WeaponType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.extensions.IItemStackExtension;

@ParametersAreNonnullByDefault 
@Mixin(value = ItemStack.class)
public abstract class ItemStackMixin implements IItemStackExtension {

    @Override
    public boolean canPerformAction(final ItemAbility itemAbility) {
        final ItemStack self = (ItemStack) (Object) this;
        if (self.getItem().canPerformAction(self, itemAbility))
            return true;
        return itemAbility == ItemAbilities.SHIELD_BLOCK
                && WeaponTypes.get(self.getItem()) == WeaponType.BLADE;
    }
}
