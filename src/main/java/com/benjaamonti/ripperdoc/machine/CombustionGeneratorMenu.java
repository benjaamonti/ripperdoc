package com.benjaamonti.ripperdoc.machine;

import com.benjaamonti.ripperdoc.fabrication.MachineMenu;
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

public class CombustionGeneratorMenu extends MachineMenu {
    public static final int FUEL_X = 80;
    public static final int FUEL_Y = 53;

    private final ContainerData data;

    /** Client side. */
    public CombustionGeneratorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), new ItemStackHandler(CombustionGeneratorBlockEntity.SIZE) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return CombustionGeneratorBlockEntity.isFuel(stack);
            }
        }, new SimpleContainerData(2));
    }

    public CombustionGeneratorMenu(int id, Inventory inventory, CombustionGeneratorBlockEntity generator) {
        this(id, inventory, generator.getBlockPos(), generator.items(), generator.data());
    }

    private CombustionGeneratorMenu(int id, Inventory inventory, BlockPos pos, IItemHandler items, ContainerData data) {
        super(ModMenus.COMBUSTION_GENERATOR.get(), id, inventory, pos, ModBlocks.COMBUSTION_GENERATOR.get());
        this.data = data;
        addSlot(new SlotItemHandler(items, CombustionGeneratorBlockEntity.FUEL, FUEL_X, FUEL_Y));
        addPlayerInventory(inventory, 8, 84);
        addDataSlots(data);
    }

    /** Fuel left in the item burning now, from 0 to 1. */
    public float burn() {
        return (data.get(0) & 0xFFFF) / 1000f;
    }

    public int energy() {
        return data.get(1) & 0xFFFF;
    }
}
