package dev.nekotune.critical_combat.mixin;

@FunctionalInterface
public interface ClassExtensionMixin<T> {
    public T critical_combat$getExtension();
}
