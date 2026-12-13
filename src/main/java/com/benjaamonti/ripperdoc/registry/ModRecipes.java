package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.EngineeringRecipe;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Ripperdoc.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Ripperdoc.MOD_ID);

    /** What each implant is made of at the Engineering Table. */
    public static final Supplier<RecipeType<EngineeringRecipe>> ENGINEERING = TYPES.register("engineering",
            () -> RecipeType.simple(Ripperdoc.id("engineering")));
    public static final Supplier<RecipeSerializer<EngineeringRecipe>> ENGINEERING_SERIALIZER = SERIALIZERS.register("engineering",
            //? if >=26.3 {
            /*() -> new RecipeSerializer<>(EngineeringRecipe.CODEC, EngineeringRecipe.STREAM_CODEC));
            *///?} else {
            EngineeringRecipe.Serializer::new);
            //?}

    private ModRecipes() {}
}
