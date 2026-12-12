package com.benjaamonti.ripperdoc.fabrication;

import com.benjaamonti.ripperdoc.registry.ModRecipes;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * What one item is made of at the Engineering Table: the components it's taken apart into, and the
 * components (plus its blueprint) needed to build it. Loaded from {@code data/<namespace>/recipe/},
 * so a data pack can change or add them.
 *
 * <pre>{"type": "ripperdoc:engineering", "result": {"id": "ripperdoc:cybereyes"},
 *  "components": [{"id": "ripperdoc:chrome_plating", "count": 1}, ...]}</pre>
 */
public record EngineeringRecipe(ItemStack result, List<ItemStack> components) implements Recipe<RecipeInput> {
    public static final MapCodec<EngineeringRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ItemStack.STRICT_SINGLE_ITEM_CODEC.fieldOf("result").forGetter(EngineeringRecipe::result),
            ItemStack.CODEC.listOf().fieldOf("components").forGetter(EngineeringRecipe::components)
    ).apply(i, EngineeringRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, EngineeringRecipe> STREAM_CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC, EngineeringRecipe::result,
            ItemStack.LIST_STREAM_CODEC, EngineeringRecipe::components,
            EngineeringRecipe::new);

    public EngineeringRecipe {
        components = List.copyOf(components);
    }

    /** Never matches a crafting grid: the Engineering Table looks these up by result. */
    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    /** Keeps these out of the vanilla recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ENGINEERING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ENGINEERING.get();
    }

    public static final class Serializer implements RecipeSerializer<EngineeringRecipe> {
        @Override
        public MapCodec<EngineeringRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EngineeringRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
