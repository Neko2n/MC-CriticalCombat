package dev.nekotune.critical_combat.mixin.minecraft.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.nekotune.critical_combat.client.gui.CCGui_;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;

@Mixin(value = Gui.class)
public abstract class GuiMixin implements ClassExtensionMixin<CCGui_> {

    @Unique
    private CCGui_ critical_combat$guiExtension;

    @Override
    public CCGui_ critical_combat$getExtension() {
        return this.critical_combat$guiExtension;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void critical_combat$initGuiExtension(final Minecraft minecraft, final CallbackInfo ci) {
        this.critical_combat$guiExtension = new CCGui_(minecraft, (Gui) (Object) this);
    }

    /**
     * Replace the game's crosshair with a custom one.
     */
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void critical_combat$replaceCrosshair(final GuiGraphics guiGraphics,
            final DeltaTracker deltaTracker, final CallbackInfo ci) {
        this.critical_combat$getExtension().crosshair.render(guiGraphics, deltaTracker);
        ci.cancel();
    }

    // @Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true)
    // private void critical_combat$hookRenderSlotPre(final GuiGraphics guiGraphics, final int x, final int y,
    //         final DeltaTracker deltaTracker, final Player player, final ItemStack stack, final int seed,
    //         final CallbackInfo ci) {
    //     this.critical_combat$getExtension().renderSlotPre(guiGraphics, x, y,
    //             deltaTracker, player, stack, seed, ci);
    // }

    // @Inject(method = "renderSlot", at = @At("RETURN"))
    // private void critical_combat$hookRenderSlotPost(final GuiGraphics guiGraphics, final int x, final int y,
    //         final DeltaTracker deltaTracker, final Player player, final ItemStack stack, final int seed,
    //         final CallbackInfo ci) {
    //     this.critical_combat$getExtension().renderSlotPost(guiGraphics, x, y,
    //             deltaTracker, player, stack, seed);
    // }
}
