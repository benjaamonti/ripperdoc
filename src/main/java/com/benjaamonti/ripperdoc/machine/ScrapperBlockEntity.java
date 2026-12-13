package com.benjaamonti.ripperdoc.machine;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.fabrication.MachineBlockEntity;
import com.benjaamonti.ripperdoc.npc.RipperdocPrices;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
//? if >=26.3 {
/*import com.benjaamonti.ripperdoc.compat.items.ItemHandlerResources;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?}

/**
 * Takes one implant at a time and breaks it into two or three pieces of scrap, by how serious the
 * part was (see {@link RipperdocPrices#scrapFor}). It needs no power. It waits while the output has
 * no room, so nothing is lost. Hoppers and pipes put implants in and take scrap out.
 */
public class ScrapperBlockEntity extends MachineBlockEntity {
    public static final int INPUT = 0;
    public static final int FIRST_OUTPUT = 1;
    public static final int OUTPUTS = 6;
    public static final int SIZE = FIRST_OUTPUT + OUTPUTS;

    private int progress;

    /** Progress in thousandths, for the screen. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? (int) (1000L * progress / ticks()) : 0;
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 1;
        }
    };

    public ScrapperBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SCRAPPER.get(), pos, state, SIZE);
    }

    /** Any implant that was made, not grown: natural parts have nothing in them to salvage. */
    public static boolean canScrap(ItemStack stack) {
        return stack.getItem() instanceof ImplantItem implant && !implant.isNatural();
    }

    public static int ticks() {
        return Math.max(1, RipperdocConfig.get(RipperdocConfig.SCRAPPER_TICKS));
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == INPUT && canScrap(stack);
    }

    /** Implants go in, only scrap comes out. */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == INPUT) return ItemStack.EMPTY;
            return items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack);
        }
    };

    public IItemHandler automation() {
        return automation;
    }

    //? if >=26.3 {
    /*private final ItemHandlerResources resources = new ItemHandlerResources(automation, items);

    public ItemHandlerResources resources() {
        return resources;
    }
    *///?}

    public ContainerData data() {
        return data;
    }

    public boolean isWorking() {
        return progress > 0;
    }

    @Override
    public void serverTick() {
        if (level == null) return;
        ItemStack input = items.getStackInSlot(INPUT);
        if (!canScrap(input) || !store(RipperdocPrices.scrapFor(input), true)) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
        } else if (++progress >= ticks()) {
            store(RipperdocPrices.scrapFor(input), false);
            items.extractItem(INPUT, 1, false);
            progress = 0;
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8f, 0.7f);
            setChanged();
        } else {
            setChanged();
        }
        boolean lit = progress > 0;
        BlockState state = getBlockState();
        if (state.hasProperty(ScrapperBlock.LIT) && state.getValue(ScrapperBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(ScrapperBlock.LIT, lit), 3);
        }
    }

    /**
     * Puts the scrap in the output slots, topping up stacks of the same kind first. With {@code simulate},
     * only says whether all of it fits.
     */
    private boolean store(List<ItemStack> scrap, boolean simulate) {
        ItemStack[] slots = new ItemStack[OUTPUTS];
        for (int i = 0; i < OUTPUTS; i++) slots[i] = items.getStackInSlot(FIRST_OUTPUT + i).copy();
        for (ItemStack piece : scrap) {
            ItemStack left = piece.copy();
            for (int i = 0; i < OUTPUTS && !left.isEmpty(); i++) {
                if (!slots[i].isEmpty() && ItemStack.isSameItemSameComponents(slots[i], left)) {
                    int move = Math.min(left.getCount(), slots[i].getMaxStackSize() - slots[i].getCount());
                    slots[i].grow(move);
                    left.shrink(move);
                }
            }
            for (int i = 0; i < OUTPUTS && !left.isEmpty(); i++) {
                if (slots[i].isEmpty()) {
                    slots[i] = left.copy();
                    left.setCount(0);
                }
            }
            if (!left.isEmpty()) return false;
        }
        if (!simulate) {
            for (int i = 0; i < OUTPUTS; i++) items.setStackInSlot(FIRST_OUTPUT + i, slots[i]);
        }
        return true;
    }

    //? if >=26.3 {
    /*@Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        progress = input.getIntOr("progress", 0);
    }
    *///?} else {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        progress = tag.getInt("progress");
    }
    //?}

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.ripperdoc.scrapper");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ScrapperMenu(id, inventory, this);
    }
}
