package com.benjaamonti.ripperdoc.compat.jei;

import com.benjaamonti.ripperdoc.fabrication.BlueprintItem;
import com.benjaamonti.ripperdoc.fabrication.EngineeringRecipe;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** A blueprint and the components it lists build the implant. */
public class FabricationCategory extends AbstractRecipeCategory<RecipeHolder<EngineeringRecipe>> {
    public FabricationCategory(IGuiHelper gui) {
        super(RipperdocJeiPlugin.FABRICATION, Component.translatable("ripperdoc.jei.fabrication"),
                gui.createDrawableItemLike(ModBlocks.ENGINEERING_TABLE_ITEM.get()), 140, 38);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<EngineeringRecipe> holder, IFocusGroup focuses) {
        EngineeringRecipe recipe = holder.value();
        builder.addSlot(RecipeIngredientRole.CATALYST, 1, 11)
                .setStandardSlotBackground()
                .addItemStack(BlueprintItem.of(recipe.result().getItem()))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("ripperdoc.jei.blueprint_kept")));
        int i = 0;
        for (ItemStack part : recipe.components()) {
            builder.addInputSlot(25 + (i % 3) * 18, 2 + (i / 3) * 18).setStandardSlotBackground().addItemStack(part);
            i++;
        }
        builder.addOutputSlot(118, 11).setOutputSlotBackground().addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<EngineeringRecipe> holder, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(85, 11);
    }
}
