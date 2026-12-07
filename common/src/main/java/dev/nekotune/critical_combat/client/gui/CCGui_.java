package dev.nekotune.critical_combat.client.gui;

import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import dev.nekotune.critical_combat.mixin.minecraft.client.GuiMixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;

/**
 * Extends the functionality of the Gui
 * 
 * @see GuiMixin
 */
public final class CCGui_ {

    /**
     * Returns the extension associated with the given GUI.
     * 
     * @param gui The GUI to get the extension for
     * @return CCGui extension for the given GUI
     */
    @SuppressWarnings("unchecked")
    public static CCGui_ get(final Gui gui) {
        return ((ClassExtensionMixin<CCGui_>) gui).critical_combat$getExtension();
    }

    // private static final float DISABLED_SLOT_BRIGHTNESS = 0.5f;
    // private static final float DISABLED_SLOT_ALPHA = 0.5f;

    public final Minecraft minecraft;
    public final Gui gui;

    /**
     * Custom crosshair
     */
    public final CCCrosshair crosshair;
    
    // private boolean cleanUpRenderState = false;

    /**
     * @see GuiMixin#critical_combat$initGuiExtension
     */
    public CCGui_(final Minecraft minecraft, final Gui gui) {
        this.minecraft = minecraft;
        this.gui = gui;
        this.crosshair = new CCCrosshair(minecraft, gui);
    }

    // /** @see GuiMixin#critical_combat$hookRenderSlotPre */
    // public void renderSlotPre(final GuiGraphics guiGraphics, final int x, final int y,
    //         final DeltaTracker deltaTracker, final Player player, final ItemStack stack,
    //         final int seed, final CallbackInfo ci) {

    //     // Dim the offhand slot while it's disabled
    //     if (stack == player.getOffhandItem()
    //             && !CCPlayer_.get(player).isOffhandEnabled()) {
    //         guiGraphics.flush();
    //         RenderSystem.enableBlend();
    //         RenderSystem.defaultBlendFunc();
    //         RenderSystem.setShaderColor(DISABLED_SLOT_BRIGHTNESS, DISABLED_SLOT_BRIGHTNESS,
    //                 DISABLED_SLOT_BRIGHTNESS, DISABLED_SLOT_ALPHA);
    //         this.cleanUpRenderState = true;
    //     }
    // }

    // /** @see GuiMixin#critical_combat$hookRenderSlotPost */
    // public void renderSlotPost(final GuiGraphics guiGraphics, final int x, final int y,
    //         final DeltaTracker deltaTracker, final Player player, final ItemStack stack,
    //         final int seed) {

    //     // Clean up offhand slot dimming render state
    //     if (this.cleanUpRenderState) {
    //         guiGraphics.flush();
    //         RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    //         RenderSystem.disableBlend();
    //         this.cleanUpRenderState = false;
    //     }
    // }
}
