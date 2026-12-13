package com.benjaamonti.ripperdoc.fabrication;

import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Takes implants apart into components (sometimes leaving a blueprint if there's paper), and builds
 * implants from a blueprint and the components it lists. A redstone signal dismantles automatically.
 */
public class EngineeringTableBlockEntity extends MachineBlockEntity {
    public static final int INPUT = 0;
    public static final int PAPER = 1;
    public static final int FIRST_PART = 2;
    public static final int PARTS = 6;
    public static final int BLUEPRINT = 8;
    public static final int OUTPUT = 9;
    public static final int SIZE = 10;
    private static final int REDSTONE_INTERVAL = 25;

    private int redstoneTimer;

    /** The blueprint chance in percent, for the screen (the setting lives on the server). */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return (int) Math.round(RipperdocConfig.ENGINEERING_CHANCE.get());
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return 1;
        }
    };

    public ContainerData data() {
        return data;
    }

    public EngineeringTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENGINEERING_TABLE.get(), pos, state, SIZE);
    }

    public static boolean isValid(@Nullable Level level, int slot, ItemStack stack) {
        if (slot == INPUT) return Components.canDismantle(level, stack);
        if (slot == PAPER) return stack.is(Items.PAPER);
        if (slot >= FIRST_PART && slot < FIRST_PART + PARTS) return true; // some things need vanilla parts, like leather
        if (slot == BLUEPRINT) return BlueprintItem.target(stack) != null;
        return false;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return isValid(level, slot, stack);
    }

    @Override
    protected boolean keepsOnBreak(int slot) {
        return slot == OUTPUT;
    }

    @Override
    protected void onContentsChanged(int slot) {
        if (slot != OUTPUT) updateOutput();
    }

    // ---- Building ----

    private void updateOutput() {
        Item target = BlueprintItem.target(items.getStackInSlot(BLUEPRINT));
        ItemStack result = target != null && hasParts(Components.of(level, target)) ? new ItemStack(target) : ItemStack.EMPTY;
        if (!ItemStack.matches(result, items.getStackInSlot(OUTPUT))) items.setStackInSlot(OUTPUT, result);
    }

    private boolean hasParts(List<ItemStack> needs) {
        if (needs.isEmpty()) return false;
        for (ItemStack need : needs) {
            int have = 0;
            for (int i = FIRST_PART; i < FIRST_PART + PARTS; i++) {
                ItemStack stack = items.getStackInSlot(i);
                if (stack.is(need.getItem())) have += stack.getCount();
            }
            if (have < need.getCount()) return false;
        }
        return true;
    }

    /** Uses up the components for the implant just taken out of the output slot. */
    public void craft() {
        Item target = BlueprintItem.target(items.getStackInSlot(BLUEPRINT));
        if (target == null) return;
        for (ItemStack need : Components.of(level, target)) {
            int left = need.getCount();
            for (int i = FIRST_PART; i < FIRST_PART + PARTS && left > 0; i++) {
                if (items.getStackInSlot(i).is(need.getItem())) left -= items.extractItem(i, left, false).getCount();
            }
        }
        updateOutput();
    }

    // ---- Taking apart ----

    /** Takes one implant apart. Returns false if there's nothing to do or no room for the parts. */
    public boolean dismantle(RandomSource random) {
        if (level == null) return false;
        ItemStack input = items.getStackInSlot(INPUT);
        Item item = input.getItem();
        List<ItemStack> parts = Components.of(level, item);
        if (parts.isEmpty()) return false;

        boolean paper = !items.getStackInSlot(PAPER).isEmpty();

        // Everything has to fit even in the best case, like the original.
        ItemStackHandler test = new ItemStackHandler(PARTS);
        for (int i = 0; i < PARTS; i++) test.setStackInSlot(i, items.getStackInSlot(FIRST_PART + i).copy());
        for (ItemStack part : parts) {
            if (!insert(test, 0, part.copy())) return false;
        }
        if (paper && !insert(test, 0, BlueprintItem.of(item))) return false;

        // A part or two is lost on the way, more on harder difficulties.
        List<ItemStack> singles = new ArrayList<>();
        for (ItemStack part : parts) {
            for (int n = 0; n < part.getCount(); n++) singles.add(part.copyWithCount(1));
        }
        Difficulty difficulty = level.getDifficulty();
        int lose = difficulty == Difficulty.EASY || difficulty == Difficulty.PEACEFUL ? 1 : 2;
        lose = Math.min(lose, singles.size() - 1);
        for (int n = 0; n < lose; n++) singles.remove(random.nextInt(singles.size()));

        if (paper && random.nextFloat() < RipperdocConfig.ENGINEERING_CHANCE.get() / 100.0) {
            singles.add(BlueprintItem.of(item));
            items.extractItem(PAPER, 1, false);
        }
        for (ItemStack drop : singles) insert(items, FIRST_PART, drop);
        items.extractItem(INPUT, 1, false);

        level.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.35f, 1.4f);
        return true;
    }

    /** Puts a stack into the part slots, topping up matching stacks first. */
    private static boolean insert(ItemStackHandler handler, int first, ItemStack stack) {
        for (int i = first; i < first + PARTS && !stack.isEmpty(); i++) {
            if (!handler.getStackInSlot(i).isEmpty()) stack = handler.insertItem(i, stack, false);
        }
        for (int i = first; i < first + PARTS && !stack.isEmpty(); i++) {
            stack = handler.insertItem(i, stack, false);
        }
        return stack.isEmpty();
    }

    @Override
    public void serverTick() {
        if (level != null && (level.hasNeighborSignal(worldPosition) || level.hasNeighborSignal(worldPosition.below()))) {
            if (redstoneTimer == 0) dismantle(level.getRandom());
            redstoneTimer = (redstoneTimer + 1) % REDSTONE_INTERVAL;
        } else {
            redstoneTimer = 0;
        }
    }

    // ---- Screen ----

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.ripperdoc.engineering_table");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new EngineeringTableMenu(id, inventory, this);
    }
}
