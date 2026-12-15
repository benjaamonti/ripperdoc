package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModPotions {
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, Ripperdoc.MOD_ID);

    /** Thrown by biohacker witches: rejection II, which hurts anyone with implants until it wears off. */
    public static final DeferredHolder<Potion, Potion> REJECTION = POTIONS.register("rejection",
            () -> new Potion("rejection", new MobEffectInstance(ModEffects.REJECTION, 15 * 20, 1)));

    private ModPotions() {}
}
