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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Taking an implant apart gives back its components, minus a part or two, and maybe a blueprint. */
public class DismantlingCategory extends AbstractRecipeCategory<RecipeHolder<EngineeringRecipe>> {
    public DismantlingCategory(IGuiHelper gui) {
        super(RipperdocJeiPlugin.DISMANTLING, Component.translatable("ripperdoc.jei.dismantling"),
                gui.createDrawableItemLike(ModBlocks.ENGINEERING_TABLE_ITEM.get()), 140, 38);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<EngineeringRecipe> holder, IFocusGroup focuses) {
        EngineeringRecipe recipe = holder.value();
        builder.addInputSlot(1, 2).setStandardSlotBackground().addItemStack(recipe.result());
        builder.addSlot(RecipeIngredientRole.CATALYST, 1, 20)
                .setStandardSlotBackground()
                .addItemStack(new ItemStack(Items.PAPER))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("ripperdoc.engineering.paper")));
        int i = 0;
        for (ItemStack part : recipe.components()) {
            builder.addOutputSlot(68 + (i % 3) * 18, 2 + (i / 3) * 18)
                    .setStandardSlotBackground()
                    .addItemStack(part)
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("ripperdoc.jei.parts_lost")));
            i++;
        }
        builder.addOutputSlot(68 + (i % 3) * 18, 2 + (i / 3) * 18)
                .setStandardSlotBackground()
                .addItemStack(BlueprintItem.of(recipe.result().getItem()))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("ripperdoc.jei.blueprint_chance")));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<EngineeringRecipe> holder, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(30, 11);
    }
}
