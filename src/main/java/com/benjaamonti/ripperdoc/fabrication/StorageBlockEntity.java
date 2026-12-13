package com.benjaamonti.ripperdoc.fabrication;

import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import com.benjaamonti.ripperdoc.registry.ModTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Two rows of storage that only take one kind of item: the Blueprint Archive holds blueprints and
 * the Component Box holds components. The box keeps its contents when it's broken, like a shulker box.
 */
public class StorageBlockEntity extends MachineBlockEntity {
    public static final int SIZE = 18;

    public enum Kind {
        ARCHIVE("block.ripperdoc.blueprint_archive"),
        COMPONENT_BOX("block.ripperdoc.component_box");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public boolean accepts(ItemStack stack) {
            return this == ARCHIVE ? stack.getItem() instanceof BlueprintItem : stack.is(ModTags.COMPONENTS);
        }
    }

    private final Kind kind;

    public StorageBlockEntity(BlockPos pos, BlockState state, Kind kind) {
        super(kind == Kind.ARCHIVE ? ModBlockEntities.BLUEPRINT_ARCHIVE.get() : ModBlockEntities.COMPONENT_BOX.get(), pos, state, SIZE);
        this.kind = kind;
    }

    public static StorageBlockEntity archive(BlockPos pos, BlockState state) {
        return new StorageBlockEntity(pos, state, Kind.ARCHIVE);
    }

    public static StorageBlockEntity componentBox(BlockPos pos, BlockState state) {
        return new StorageBlockEntity(pos, state, Kind.COMPONENT_BOX);
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return kind.accepts(stack);
    }

    @Override
    public boolean dropsContents() {
        return kind == Kind.ARCHIVE;
    }

    private List<ItemStack> contents() {
        List<ItemStack> list = new ArrayList<>();
        for (int i = 0; i < items.getSlots(); i++) list.add(items.getStackInSlot(i));
        return list;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        if (kind != Kind.COMPONENT_BOX) return;
        NonNullList<ItemStack> stored = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        input.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(stored);
        for (int i = 0; i < SIZE; i++) items.setStackInSlot(i, stored.get(i));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (kind == Kind.COMPONENT_BOX) components.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(contents()));
    }

    //? if >=26.3 {
    /*@Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(net.minecraft.world.level.storage.ValueOutput output) {
        super.removeComponentsFromTag(output);
        if (kind == Kind.COMPONENT_BOX) output.discard("items");
    }
    *///?} else {
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        if (kind == Kind.COMPONENT_BOX) tag.remove("items");
    }
    //?}

    @Override
    public void writeOpenData(RegistryFriendlyByteBuf buf) {
        super.writeOpenData(buf);
        buf.writeEnum(kind);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(kind.name);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new StorageMenu(id, inventory, this);
    }
}
