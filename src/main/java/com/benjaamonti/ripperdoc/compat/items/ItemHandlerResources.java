//? if >=26.3 {
/*package com.benjaamonti.ripperdoc.compat.items;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

// Shows a machine's slots to hoppers and pipes through NeoForge's transfer API. The rules (what goes
// in, what may come out) come from the view; the slots themselves are saved before each change so a
// transaction that's rolled back puts them back as they were. The machine only hears about the slots
// that really changed, once the whole transaction is committed.
public class ItemHandlerResources extends SnapshotJournal<List<ItemStack>> implements ResourceHandler<ItemResource> {
    private final IItemHandler view;
    private final ItemStackHandler slots;

    public ItemHandlerResources(IItemHandler view, ItemStackHandler slots) {
        this.view = view;
        this.slots = slots;
    }

    @Override
    public int size() {
        return view.getSlots();
    }

    @Override
    public ItemResource getResource(int index) {
        return ItemResource.of(view.getStackInSlot(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        return view.getStackInSlot(index).getCount();
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        int limit = view.getSlotLimit(index);
        return resource.isEmpty() ? limit : Math.min(limit, resource.getMaxStackSize());
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return !resource.isEmpty() && view.isItemValid(index, resource.toStack());
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (resource.isEmpty() || amount <= 0) return 0;
        ItemStack stack = resource.toStack(amount);
        int fits = amount - view.insertItem(index, stack, true).getCount();
        if (fits <= 0) return 0;
        updateSnapshots(transaction);
        slots.setQuiet(true);
        try {
            return fits - view.insertItem(index, resource.toStack(fits), false).getCount();
        } finally {
            slots.setQuiet(false);
        }
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (resource.isEmpty() || amount <= 0 || !resource.matches(view.getStackInSlot(index))) return 0;
        int out = view.extractItem(index, amount, true).getCount();
        if (out <= 0) return 0;
        updateSnapshots(transaction);
        slots.setQuiet(true);
        try {
            return view.extractItem(index, out, false).getCount();
        } finally {
            slots.setQuiet(false);
        }
    }

    @Override
    protected List<ItemStack> createSnapshot() {
        List<ItemStack> copy = new ArrayList<>(slots.getSlots());
        for (int i = 0; i < slots.getSlots(); i++) copy.add(slots.getStackInSlot(i).copy());
        return copy;
    }

    @Override
    protected void revertToSnapshot(List<ItemStack> snapshot) {
        slots.setQuiet(true);
        try {
            for (int i = 0; i < snapshot.size(); i++) slots.setStackInSlot(i, snapshot.get(i));
        } finally {
            slots.setQuiet(false);
        }
    }

    @Override
    protected void onRootCommit(List<ItemStack> before) {
        for (int i = 0; i < before.size(); i++) {
            if (!ItemStack.matches(before.get(i), slots.getStackInSlot(i))) slots.onContentsChanged(i);
        }
    }
}
*///?}
