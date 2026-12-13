package com.benjaamonti.ripperdoc.mixin;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a full borg clear its exhaustion, which 26.3 no longer offers a setter for. */
@Mixin(FoodData.class)
public interface FoodDataAccessor {
    @Accessor("exhaustionLevel")
    void ripperdoc$setExhaustion(float exhaustion);
}
