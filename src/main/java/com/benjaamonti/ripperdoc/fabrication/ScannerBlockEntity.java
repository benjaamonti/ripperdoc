package com.benjaamonti.ripperdoc.fabrication;

import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Slowly studies an implant without destroying it. With paper loaded, each finished scan has a
 * chance to print the implant's blueprint; more copies of the implant raise the chance.
 */
public class ScannerBlockEntity extends MachineBlockEntity {
    public static final int SCAN = 0;
    public static final int PAPER = 1;
    public static final int OUTPUT = 2;
    public static final int SIZE = 3;
    public static final int MAX_CHANCE = 50;

    private int ticks;

    /** Progress in thousandths and the chance in percent, for the screen. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? (int) (1000L * ticks / scanTime()) : chancePercent();
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 2;
        }
    };

    public ScannerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SCANNER.get(), pos, state, SIZE);
    }

    public static boolean isValid(@Nullable Level level, int slot, ItemStack stack) {
        if (slot == SCAN) return Components.canDismantle(level, stack);
        if (slot == PAPER) return stack.is(Items.PAPER);
        return false;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return isValid(level, slot, stack);
    }

    public ContainerData data() {
        return data;
    }

    private static int scanTime() {
        return Math.max(1, RipperdocConfig.SCANNER_TIME.get());
    }

    private int chancePercent() {
        ItemStack scanned = items.getStackInSlot(SCAN);
        if (scanned.isEmpty()) return 0;
        double chance = RipperdocConfig.SCANNER_CHANCE.get() + RipperdocConfig.SCANNER_CHANCE_PER_EXTRA.get() * (scanned.getCount() - 1);
        return (int) Math.min(MAX_CHANCE, chance);
    }

    private boolean canScan() {
        return Components.canDismantle(level, items.getStackInSlot(SCAN))
                && !items.getStackInSlot(PAPER).isEmpty()
                && items.getStackInSlot(OUTPUT).isEmpty();
    }

    @Override
    public void serverTick() {
        if (level == null) return;
        if (!canScan()) {
            if (ticks != 0) {
                ticks = 0;
                setChanged();
            }
            return;
        }
        if (++ticks < scanTime()) {
            if (ticks % 20 == 0) setChanged();
            return;
        }
        ticks = 0;
        if (level.getRandom().nextFloat() < chancePercent() / 100f) {
            items.setStackInSlot(OUTPUT, BlueprintItem.of(items.getStackInSlot(SCAN).getItem()));
            items.extractItem(PAPER, 1, false);
            level.playSound(null, worldPosition, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
        setChanged();
    }

    //? if >=26.3 {
    /*@Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        ticks = input.getIntOr("ticks", 0);
    }
    *///?} else {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ticks = tag.getInt("ticks");
    }
    //?}

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.ripperdoc.scanner");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ScannerMenu(id, inventory, this);
    }
}
