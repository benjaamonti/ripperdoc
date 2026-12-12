package com.benjaamonti.ripperdoc.fabrication;

import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public class StorageMenu extends MachineMenu {
    private final StorageBlockEntity.Kind kind;

    /** Client side. */
    public StorageMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), buf.readEnum(StorageBlockEntity.Kind.class));
    }

    private StorageMenu(int id, Inventory inventory, BlockPos pos, StorageBlockEntity.Kind kind) {
        this(id, inventory, pos, kind, new ItemStackHandler(StorageBlockEntity.SIZE) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return kind.accepts(stack);
            }
        });
    }

    public StorageMenu(int id, Inventory inventory, StorageBlockEntity storage) {
        this(id, inventory, storage.getBlockPos(), storage.kind(), storage.items());
    }

    private StorageMenu(int id, Inventory inventory, BlockPos pos, StorageBlockEntity.Kind kind, IItemHandler items) {
        super(ModMenus.STORAGE.get(), id, inventory, pos, block(kind));
        this.kind = kind;
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new SlotItemHandler(items, col + row * 9, 8 + col * 18, 18 + row * 18));
            }
        }
        addPlayerInventory(inventory, 8, 68);
    }

    private static Block block(StorageBlockEntity.Kind kind) {
        return kind == StorageBlockEntity.Kind.ARCHIVE ? ModBlocks.BLUEPRINT_ARCHIVE.get() : ModBlocks.COMPONENT_BOX.get();
    }

    public StorageBlockEntity.Kind kind() {
        return kind;
    }
}
