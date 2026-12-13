package com.benjaamonti.ripperdoc.forge;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What the iridium forge makes of an implant and an iridium ingot. A titanium part becomes its
 * iridium version, stronger and lighter on humanity; any other implant that wears out gets an iridium
 * coating and stops wearing. Either way, what the stack already had (military grade, settings) stays.
 * Two power implants are rebuilt too: the arterial turbine into its iridium version, and the metabolic
 * generator into the internal reactor, which takes a whole iridium block.
 */
public final class IridiumForge {
    private IridiumForge() {}

    /** The iridium version of a titanium part, or air if it has none. */
    public static Item upgradeOf(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals(Ripperdoc.MOD_ID)) return Items.AIR;
        String path = id.getPath();
        String upgraded;
        if (path.startsWith("titanium_")) upgraded = "iridium_" + path.substring("titanium_".length());
        else if (path.equals("flexible_titanium_skeleton")) upgraded = "flexible_iridium_skeleton";
        else if (path.equals("arterial_turbine")) upgraded = "iridium_arterial_turbine";
        else if (path.equals("metabolic_generator")) upgraded = "internal_reactor";
        else return Items.AIR;
        Item result = BuiltInRegistries.ITEM.get(Ripperdoc.id(upgraded));
        return result instanceof ImplantItem ? result : Items.AIR;
    }

    /** True for the iridium parts themselves, which only the forge makes. */
    public static boolean isIridiumPart(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals(Ripperdoc.MOD_ID) && item instanceof ImplantItem
                && (id.getPath().startsWith("iridium_") || id.getPath().equals("flexible_iridium_skeleton")
                        || id.getPath().equals("internal_reactor"));
    }

    public static boolean isMaterial(ItemStack stack) {
        return stack.is(ModItems.IRIDIUM_INGOT.get()) || stack.is(com.benjaamonti.ripperdoc.registry.ModBlocks.IRIDIUM_BLOCK_ITEM.get());
    }

    /** The reactor takes a whole iridium block; everything else takes one ingot. */
    public static Item materialFor(Item upgrade) {
        return upgrade == ModItems.INTERNAL_REACTOR.get()
                ? com.benjaamonti.ripperdoc.registry.ModBlocks.IRIDIUM_BLOCK_ITEM.get()
                : ModItems.IRIDIUM_INGOT.get();
    }

    /** True if the forge can do something with this implant. */
    public static boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof ImplantItem
                && (upgradeOf(stack.getItem()) != Items.AIR || Wear.canWear(stack));
    }

    /** What comes out, or an empty stack if this pair makes nothing. */
    public static ItemStack result(ItemStack implant, ItemStack material) {
        if (implant.isEmpty() || !isMaterial(material) || !(implant.getItem() instanceof ImplantItem)) return ItemStack.EMPTY;
        Item upgrade = upgradeOf(implant.getItem());
        ItemStack out;
        if (upgrade != Items.AIR) {
            if (!material.is(materialFor(upgrade))) return ItemStack.EMPTY;
            out = implant.transmuteCopy(upgrade, 1);
            // The reactor can't be switched off, so a switched-off generator doesn't stay off inside it.
            if (!((ImplantItem) upgrade).isToggleable()) out.remove(ModDataComponents.ENABLED.get());
        } else if (Wear.canWear(implant) && material.is(ModItems.IRIDIUM_INGOT.get())) {
            out = implant.copyWithCount(1);
            out.set(ModDataComponents.IRIDIUM_COATED.get(), true);
        } else {
            return ItemStack.EMPTY;
        }
        // Reforged: whatever wear it had is gone with the old surface.
        out.remove(ModDataComponents.WEAR.get());
        return out;
    }
}
