package dev.nekotune.critical_combat.mixin.minecraft.common;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.nekotune.critical_combat.common.core.extension.CCItem_;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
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
     * 
     * @implNote No registries are available here, so this relies on the capability
     *           having been looked up by getUseDuration or use, which always run
     *           first.
     */
    @Inject(method = "getUseAnimation", at = @At("RETURN"), cancellable = true)
    private void critical_combat$bladeBlockUseAnimation(final CallbackInfoReturnable<UseAnim> cir) {
        if (cir.getReturnValue() == UseAnim.NONE
                && this.critical_combat$itemExtension.canBlock()) {
            cir.setReturnValue(UseAnim.BLOCK);
        }
    }

    /**
     * Set the use duration in ticks for blocking with BLADE-type weapons
     */
    @Inject(method = "getUseDuration", at = @At("RETURN"), cancellable = true)
    private void critical_combat$bladeBlockUseDuration(final ItemStack stack, final LivingEntity entity,
            final CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() == 0
                && this.critical_combat$itemExtension.canBlock()) {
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
        if (r.getResult() == InteractionResult.PASS
                && this.critical_combat$itemExtension.canBlock()) {
            final ItemStack itemStack = player.getItemInHand(usedHand);
            player.startUsingItem(usedHand);
            cir.setReturnValue(InteractionResultHolder.consume(itemStack));
        }
    }
}
