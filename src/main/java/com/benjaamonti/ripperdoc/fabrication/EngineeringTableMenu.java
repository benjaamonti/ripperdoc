package com.benjaamonti.ripperdoc.fabrication;

import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModMenus;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public class EngineeringTableMenu extends MachineMenu {
    public static final int BUTTON_DISMANTLE = 0;

    @Nullable
    private final EngineeringTableBlockEntity table;
    private final ContainerData data;

    /** Client side. */
    public EngineeringTableMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), new ItemStackHandler(EngineeringTableBlockEntity.SIZE) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return EngineeringTableBlockEntity.isValid(inventory.player.level(), slot, stack);
            }
        }, null, new SimpleContainerData(1));
    }

    public EngineeringTableMenu(int id, Inventory inventory, EngineeringTableBlockEntity table) {
        this(id, inventory, table.getBlockPos(), table.items(), table, table.data());
    }

    private EngineeringTableMenu(int id, Inventory inventory, BlockPos pos, IItemHandler items,
                                 @Nullable EngineeringTableBlockEntity table, ContainerData data) {
        super(ModMenus.ENGINEERING_TABLE.get(), id, inventory, pos, ModBlocks.ENGINEERING_TABLE.get());
        this.table = table;
        this.data = data;
        addSlot(new SlotItemHandler(items, EngineeringTableBlockEntity.INPUT, 15, 20));
        addSlot(new SlotItemHandler(items, EngineeringTableBlockEntity.PAPER, 15, 56));
        for (int i = 0; i < EngineeringTableBlockEntity.PARTS; i++) {
            addSlot(new SlotItemHandler(items, EngineeringTableBlockEntity.FIRST_PART + i, 71 + (i % 3) * 18, 20 + (i / 3) * 18));
        }
        addSlot(new SlotItemHandler(items, EngineeringTableBlockEntity.BLUEPRINT, 89, 60));
        addSlot(new SlotItemHandler(items, EngineeringTableBlockEntity.OUTPUT, 144, 29) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                if (EngineeringTableMenu.this.table != null) EngineeringTableMenu.this.table.craft();
                super.onTake(player, stack);
            }
        });
        addPlayerInventory(inventory, 8, 84);
        addDataSlots(data);
    }

    public int blueprintChance() {
        return data.get(0);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        // Blueprints from the inventory go to the blueprint slot before the part slots.
        Slot slot = slots.get(index);
        if (index >= machineSlots && slot.hasItem() && BlueprintItem.target(slot.getItem()) != null
                && !slots.get(EngineeringTableBlockEntity.BLUEPRINT).hasItem()) {
            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (moveItemStackTo(stack, EngineeringTableBlockEntity.BLUEPRINT, EngineeringTableBlockEntity.BLUEPRINT + 1, false)) {
                if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
                else slot.setChanged();
                return original;
            }
        }
        return super.quickMoveStack(player, index);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_DISMANTLE && table != null) {
            table.dismantle(player.getRandom());
            return true;
        }
        return false;
    }
}
