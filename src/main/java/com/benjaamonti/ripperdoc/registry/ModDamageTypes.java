package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Damage types are data-driven; the json files live in {@code data/ripperdoc/damage_type}.
 */
public final class ModDamageTypes {
    public static final ResourceKey<DamageType> REJECTION = key("rejection");
    public static final ResourceKey<DamageType> BRAINLESS = key("brainless");
    public static final ResourceKey<DamageType> HEARTLESS = key("heartless");
    public static final ResourceKey<DamageType> SPINELESS = key("spineless");
    public static final ResourceKey<DamageType> NO_MUSCLES = key("no_muscles");
    public static final ResourceKey<DamageType> SURGERY = key("surgery");
    public static final ResourceKey<DamageType> SHORT_CIRCUIT = key("short_circuit");
    public static final ResourceKey<DamageType> BLACK_ICE = key("black_ice");
    public static final ResourceKey<DamageType> CYBERPSYCHOSIS = key("cyberpsychosis");
    public static final ResourceKey<DamageType> IRIDIUM_POISONING = key("iridium_poisoning");

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Ripperdoc.id(name));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> type) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type));
    }

    /** Damage caused by someone, like a hacker. */
    public static DamageSource source(Level level, ResourceKey<DamageType> type, net.minecraft.world.entity.Entity attacker) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), attacker);
    }

    public static DamageSource rejection(Level level) {
        return source(level, REJECTION);
    }

    private ModDamageTypes() {}
}
