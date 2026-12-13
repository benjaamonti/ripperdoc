package com.benjaamonti.ripperdoc.compat.jei;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.fabrication.BlueprintItem;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.fabrication.EngineeringRecipe;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModRecipes;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

/**
 * Shows the Engineering Table's recipes in JEI: building an implant from a blueprint and components, and
 * taking one apart. JEI finds this class by its annotation and only loads it when JEI is installed.
 */
@JeiPlugin
public class RipperdocJeiPlugin implements IModPlugin {
    public static final RecipeType<RecipeHolder<EngineeringRecipe>> FABRICATION =
            RecipeType.createRecipeHolderType(Ripperdoc.id("fabrication"));
    public static final RecipeType<RecipeHolder<EngineeringRecipe>> DISMANTLING =
            RecipeType.createRecipeHolderType(Ripperdoc.id("dismantling"));

    @Override
    public ResourceLocation getPluginUid() {
        return Ripperdoc.id("jei");
    }

    /** The creative tab's icon is not a real item, so it stays out of the item list. */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK,
                List.of(ModItems.TAB_ICON.get().getDefaultInstance()));
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        // Each blueprint is its own entry, keyed on the implant it builds.
        registration.registerSubtypeInterpreter(ModItems.BLUEPRINT.get(), new ISubtypeInterpreter<ItemStack>() {
            @Override
            @Nullable
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return BlueprintItem.target(stack);
            }

            //? if <26.3 {
            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                Item target = BlueprintItem.target(stack);
                return target == null ? "" : BuiltInRegistries.ITEM.getKey(target).toString();
            }
            //?}
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new FabricationCategory(gui), new DismantlingCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        List<RecipeHolder<EngineeringRecipe>> recipes = List.copyOf(Components.all(level));
        registration.addRecipes(FABRICATION, recipes);
        registration.addRecipes(DISMANTLING, recipes);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModBlocks.ENGINEERING_TABLE_ITEM.get(), FABRICATION, DISMANTLING);
    }
}
