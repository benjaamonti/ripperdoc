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
        else return Items.AIR;
        Item result = BuiltInRegistries.ITEM.get(Ripperdoc.id(upgraded));
        return result instanceof ImplantItem ? result : Items.AIR;
    }

    /** True for the iridium parts themselves, which only the forge makes. */
    public static boolean isIridiumPart(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals(Ripperdoc.MOD_ID) && item instanceof ImplantItem
                && (id.getPath().startsWith("iridium_") || id.getPath().equals("flexible_iridium_skeleton"));
    }

    public static boolean isMaterial(ItemStack stack) {
        return stack.is(ModItems.IRIDIUM_INGOT.get());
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
            out = implant.transmuteCopy(upgrade, 1);
        } else if (Wear.canWear(implant)) {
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
