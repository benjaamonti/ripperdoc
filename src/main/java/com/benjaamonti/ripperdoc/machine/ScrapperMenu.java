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

/** The implant on the left, an arrow, and two rows of three slots for the scrap. */
public class ScrapperMenu extends MachineMenu {
    public static final int INPUT_X = 35;
    public static final int INPUT_Y = 35;
    public static final int OUTPUT_X = 98;
    public static final int OUTPUT_Y = 26;

    private final ContainerData data;

    /** Client side. */
    public ScrapperMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), new ItemStackHandler(ScrapperBlockEntity.SIZE) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot == ScrapperBlockEntity.INPUT && ScrapperBlockEntity.canScrap(stack);
            }
        }, new SimpleContainerData(1));
    }

    public ScrapperMenu(int id, Inventory inventory, ScrapperBlockEntity scrapper) {
        this(id, inventory, scrapper.getBlockPos(), scrapper.items(), scrapper.data());
    }

    private ScrapperMenu(int id, Inventory inventory, BlockPos pos, IItemHandler items, ContainerData data) {
        super(ModMenus.SCRAPPER.get(), id, inventory, pos, ModBlocks.SCRAPPER.get());
        this.data = data;
        addSlot(new SlotItemHandler(items, ScrapperBlockEntity.INPUT, INPUT_X, INPUT_Y));
        for (int i = 0; i < ScrapperBlockEntity.OUTPUTS; i++) {
            addSlot(new SlotItemHandler(items, ScrapperBlockEntity.FIRST_OUTPUT + i, OUTPUT_X + (i % 3) * 18, OUTPUT_Y + (i / 3) * 18));
        }
        addPlayerInventory(inventory, 8, 84);
        addDataSlots(data);
    }

    /** How far the implant in is from coming apart, from 0 to 1. */
    public float progress() {
        return (data.get(0) & 0xFFFF) / 1000f;
    }
}
