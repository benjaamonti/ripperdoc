//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.compat.items;

import net.minecraft.world.item.ItemStack;

// NeoForge dropped its slot-based item handlers in favour of the transfer API. The mod's machines
// only need a few slots of their own, so these classes keep the old shape for the code they share
// with 1.21.1, where Stonecutter points the imports at NeoForge's own classes.
public interface IItemHandler {
    int getSlots();

    ItemStack getStackInSlot(int slot);

    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, ItemStack stack);
}
*///?}
