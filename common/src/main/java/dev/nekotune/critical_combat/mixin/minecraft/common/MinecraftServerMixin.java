package dev.nekotune.critical_combat.mixin.minecraft.common;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import dev.nekotune.critical_combat.common.server.extension.CCMinecraftServer_;
import dev.nekotune.critical_combat.mixin.ClassExtensionMixin;
import net.minecraft.server.MinecraftServer;

@Mixin(value = MinecraftServer.class)
public abstract class MinecraftServerMixin implements ClassExtensionMixin<CCMinecraftServer_> {

    @Unique
    private final CCMinecraftServer_ critical_combat$serverExtension = new CCMinecraftServer_(
            (MinecraftServer) (Object) this);

    @Override
    public CCMinecraftServer_ critical_combat$getExtension() {
        return this.critical_combat$serverExtension;
    }
}
