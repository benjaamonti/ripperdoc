package com.benjaamonti.ripperdoc.fabrication;

import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public class ScannerMenu extends MachineMenu {
    private final ContainerData data;

    /** Client side. */
    public ScannerMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), new ItemStackHandler(ScannerBlockEntity.SIZE) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return ScannerBlockEntity.isValid(inventory.player.level(), slot, stack);
            }
        }, new SimpleContainerData(2));
    }

    public ScannerMenu(int id, Inventory inventory, ScannerBlockEntity scanner) {
        this(id, inventory, scanner.getBlockPos(), scanner.items(), scanner.data());
    }

    private ScannerMenu(int id, Inventory inventory, BlockPos pos, IItemHandler items, ContainerData data) {
        super(ModMenus.SCANNER.get(), id, inventory, pos, ModBlocks.SCANNER.get());
        this.data = data;
        addSlot(new SlotItemHandler(items, ScannerBlockEntity.SCAN, 35, 35));
        addSlot(new SlotItemHandler(items, ScannerBlockEntity.PAPER, 15, 57));
        addSlot(new SlotItemHandler(items, ScannerBlockEntity.OUTPUT, 141, 57) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addPlayerInventory(inventory, 8, 84);
        addDataSlots(data);
    }

    /** From 0 to 1. */
    public float progress() {
        return (data.get(0) & 0xFFFF) / 1000f;
    }

    public int chance() {
        return data.get(1);
    }
}
