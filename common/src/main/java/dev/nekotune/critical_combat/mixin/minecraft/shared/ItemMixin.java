package dev.nekotune.critical_combat.mixin.minecraft.shared;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.nekotune.critical_combat.CCConfig;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.shared.WeaponType;
import dev.nekotune.critical_combat.shared.extensions.CCItem_;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

@Mixin(value = Item.class)
public class ItemMixin implements ClassExtensionMixin<CCItem_> {

    @Unique
    private final CCItem_ critical_combat$itemExtension = new CCItem_((Item) (Object) this);

    @Override
    public CCItem_ critical_combat$getExtension() {
        return this.critical_combat$itemExtension;
    }

    /**
     * Set the UseAnim for blocking with BLADE-type weapons
     */
    @Inject(method = "getUseAnimation", at = @At("RETURN"), cancellable = true)
    private void critical_combat$bladeBlockUseAnimation(final CallbackInfoReturnable<UseAnim> cir) {
        if (cir.getReturnValue() == UseAnim.NONE && this.isUseableBlade()) {
            cir.setReturnValue(UseAnim.BLOCK);
        }
    }

    /**
     * Set the use duration in ticks for blocking with BLADE-type weapons
     */
    @Inject(method = "getUseDuration", at = @At("RETURN"), cancellable = true)
    private void critical_combat$bladeBlockUseDuration(final CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() == 0 && this.isUseableBlade()) {
            cir.setReturnValue(72000);
        }
    }

    /**
     * Set the interaction result for blocking with BLADE-type weapons
     */
    @Inject(method = "use", at = @At("RETURN"), cancellable = true)
    private void critical_combat$bladeBlockUse(final Level level, final Player player,
            final InteractionHand usedHand, final CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        final InteractionResultHolder<ItemStack> r = cir.getReturnValue();
        if (r.getResult() == InteractionResult.PASS && this.isUseableBlade()) {
            final ItemStack itemStack = player.getItemInHand(usedHand);
            player.startUsingItem(usedHand);
            cir.setReturnValue(InteractionResultHolder.consume(itemStack));
        }
    }

    @Unique
    private boolean isUseableBlade() {
        return this.critical_combat$itemExtension.getWeaponType() == WeaponType.BLADE
                && CCConfig.BLADE_BLOCK_ENABLED.get();
    }
}
