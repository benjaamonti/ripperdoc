package com.benjaamonti.ripperdoc.fabrication;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Shared parts of the fabrication blocks: an item handler that's saved and dropped. */
public abstract class MachineBlockEntity extends BlockEntity implements MenuProvider {
    protected final ItemStackHandler items;

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size) {
        super(type, pos, state);
        this.items = new ItemStackHandler(size) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                MachineBlockEntity.this.onContentsChanged(slot);
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return MachineBlockEntity.this.isItemValid(slot, stack);
            }
        };
    }

    public ItemStackHandler items() {
        return items;
    }

    protected void onContentsChanged(int slot) {}

    /** What the client menu reads when the screen opens. */
    public void writeOpenData(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
    }

    public abstract boolean isItemValid(int slot, ItemStack stack);

    public void serverTick() {}

    public boolean dropsContents() {
        return true;
    }

    //? if >=26.3 {
    /*@Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (dropsContents()) dropContents();
    }
    *///?}
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < items.getSlots(); i++) {
            if (!keepsOnBreak(i)) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(i));
            }
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    /** Slots whose contents only exist as a preview, like a crafting result. */
    protected boolean keepsOnBreak(int slot) {
        return false;
    }

    //? if >=26.3 {
    /*@Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        items.serialize(output.child("items"));
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        input.child("items").ifPresent(items::deserialize);
    }
    *///?} else {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("items")) items.deserializeNBT(registries, tag.getCompound("items"));
    }
    //?}
}
