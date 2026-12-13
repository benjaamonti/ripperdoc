package com.benjaamonti.ripperdoc.fabrication;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.item.KatanaItem;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModRecipes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * What each implant (and the katana and clothes) is made of. The Engineering Table takes an implant
 * apart into these, and builds one from a blueprint and these. The lists are {@link EngineeringRecipe}s
 * in {@code data/ripperdoc/recipe/engineering/}, with the original Cyberware's counts.
 */
public final class Components {
    public static final String ACTUATOR = "actuator";
    public static final String BIOREACTOR = "bioreactor";
    public static final String TITANIUM_MESH = "titanium_mesh";
    public static final String CIRCUITRY = "solid_state_circuitry";
    public static final String CHROME_PLATING = "chrome_plating";
    public static final String FIBER_OPTICS = "fiber_optics";
    public static final String FULLERENE = "fullerene_microstructures";
    public static final String SYNTHETIC_NERVES = "synthetic_nerves";
    public static final String STORAGE_CELL = "storage_cell";
    public static final String MICROELECTRIC_CELLS = "microelectric_cells";

    public static final List<String> ALL = List.of(ACTUATOR, BIOREACTOR, TITANIUM_MESH, CIRCUITRY, CHROME_PLATING,
            FIBER_OPTICS, FULLERENE, SYNTHETIC_NERVES, STORAGE_CELL, MICROELECTRIC_CELLS);

    private Components() {}

    /** The recipe that makes the item, or null if it can't be taken apart or built. */
    @Nullable
    public static EngineeringRecipe recipe(@Nullable Level level, Item item) {
        if (level == null) return null;
        for (RecipeHolder<EngineeringRecipe> holder : all(level)) {
            if (holder.value().result().is(item)) return holder.value();
        }
        return null;
    }

    /** Every Engineering Table recipe the level knows about. */
    public static Collection<RecipeHolder<EngineeringRecipe>> all(@Nullable Level level) {
        if (level == null) return List.of();
        //? if >=26.3 {
        /*if (level instanceof ServerLevel server) return server.recipeAccess().recipeMap().byType(ModRecipes.ENGINEERING.get());
        return clientRecipes;
        *///?} else {
        return level.getRecipeManager().getAllRecipesFor(ModRecipes.ENGINEERING.get());
        //?}
    }

    //? if >=26.3 {
    /*// The client doesn't load recipes itself: the server sends these when a player joins or the
    // data packs reload, see RecipeSync.
    private static Collection<RecipeHolder<EngineeringRecipe>> clientRecipes = List.of();

    public static void setClientRecipes(Collection<RecipeHolder<EngineeringRecipe>> recipes) {
        clientRecipes = List.copyOf(recipes);
    }
    *///?}

    /** The components an item is made of, or an empty list if it can't be taken apart. */
    public static List<ItemStack> of(@Nullable Level level, Item item) {
        EngineeringRecipe recipe = recipe(level, item);
        if (recipe == null) return List.of();
        List<ItemStack> stacks = new ArrayList<>(recipe.components().size());
        for (ItemStack part : recipe.components()) stacks.add(part.copy());
        return stacks;
    }

    public static boolean canDismantle(@Nullable Level level, ItemStack stack) {
        return !stack.isEmpty() && recipe(level, stack.getItem()) != null;
    }

    /** This mod's items that a blueprint can be made of, for the creative tab. */
    public static List<Item> blueprintable() {
        List<Item> items = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Ripperdoc.MOD_ID)) continue;
            // The creative capacitor is for testing, the sonar only comes off a chromed warden and the
            // psycho drive only off a cyberpsycho, so none of them has a recipe.
            boolean implant = item instanceof ImplantItem implantItem && !implantItem.isNatural()
                    && item != ModItems.CREATIVE_CAPACITOR.get() && item != ModItems.SONAR_IMPLANT.get()
                    && item != ModItems.PSYCHO_DRIVE.get()
                    // Iridium parts come out of the iridium forge, not off a blueprint.
                    && !com.benjaamonti.ripperdoc.forge.IridiumForge.isIridiumPart(item);
            if (implant || item instanceof KatanaItem || ModItems.isClothing(item)
                    || item instanceof com.benjaamonti.ripperdoc.pet.PetImplantItem) items.add(item);
        }
        items.sort((a, b) -> BuiltInRegistries.ITEM.getKey(a).compareTo(BuiltInRegistries.ITEM.getKey(b)));
        return items;
    }
}
