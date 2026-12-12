package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Damage types are data-driven; the json files live in {@code data/ripperdoc/damage_type}.
 */
public final class ModDamageTypes {
    public static final ResourceKey<DamageType> REJECTION = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Ripperdoc.MOD_ID, "rejection"));

    public static DamageSource rejection(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(REJECTION));
    }

    private ModDamageTypes() {}
}
