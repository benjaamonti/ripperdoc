package com.benjaamonti.ripperdoc.surgery;

import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.registry.ModBlocks;
import com.benjaamonti.ripperdoc.registry.ModMenus;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * The Surgery Chamber's planning screen: nine slots for implants to put in, and the patient's body, where
 * installed implants can be marked to come out. Marks travel to the client as bits. When the
 * patient is someone else, the client gets a copy of their body as it was when the screen opened.
 */
public class SurgeryMenu extends AbstractContainerMenu {
    /** Width of the screen, which the slots are centred in. Kept here because the server lays out slots too. */
    public static final int WIDTH = 304;
    public static final int STAGED_X = (WIDTH - 9 * 18) / 2 + 1;
    public static final int STAGED_Y = 123;
    public static final int INVENTORY_X = STAGED_X;
    public static final int INVENTORY_Y = 169;
    /** Enough bits for every slot of every body part. */
    public static final int MARK_WORDS = 8;

    private final ContainerLevelAccess access;
    private final ContainerData markBits;
    private final BlockPos pos;
    @Nullable
    private final SurgeryChamberBlockEntity surgeon;
    /** Client side: the body of someone else being operated on, or null for the player's own. */
    @Nullable
    private final CyberwareData otherPatient;

    /** Client side. */
    public SurgeryMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), new ItemStackHandler(SurgeryChamberBlockEntity.STAGED_SLOTS) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return isImplant(stack);
            }
        }, new SimpleContainerData(MARK_WORDS), null, buf.readBoolean() ? CyberwareData.STREAM_CODEC.decode(buf) : null);
    }

    /** Server side. */
    public SurgeryMenu(int id, Inventory inventory, SurgeryChamberBlockEntity surgeon) {
        this(id, inventory, surgeon.getBlockPos(), surgeon.staged(), new MarkBits(surgeon, inventory.player), surgeon, null);
    }

    private SurgeryMenu(int id, Inventory inventory, BlockPos pos, ItemStackHandler staged, ContainerData markBits,
                        @Nullable SurgeryChamberBlockEntity surgeon, @Nullable CyberwareData otherPatient) {
        super(ModMenus.SURGERY.get(), id);
        this.pos = pos;
        this.surgeon = surgeon;
        this.otherPatient = otherPatient;
        this.markBits = markBits;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);

        for (int i = 0; i < SurgeryChamberBlockEntity.STAGED_SLOTS; i++) {
            addSlot(new SlotItemHandler(staged, i, STAGED_X + i * 18, STAGED_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
        }
        addDataSlots(markBits);
    }

    public static boolean isImplant(ItemStack stack) {
        return stack.getItem() instanceof ImplantItem || stack.getItem() instanceof com.benjaamonti.ripperdoc.borg.NeuralCoreItem;
    }

    public BlockPos pos() {
        return pos;
    }

    /** Client side: the other patient's body, or null when the player plans for themselves. */
    @Nullable
    public CyberwareData otherPatient() {
        return otherPatient;
    }

    /** True if the entry at this position in the player's body list is marked to come out. */
    public boolean isMarked(int entryIndex) {
        if (entryIndex < 0 || entryIndex >= MARK_WORDS * 16) return false;
        return ((markBits.get(entryIndex / 16) & 0xFFFF) >> (entryIndex % 16) & 1) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (surgeon != null && player instanceof ServerPlayer serverPlayer) {
            surgeon.toggleMark(serverPlayer, id);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int staged = SurgeryChamberBlockEntity.STAGED_SLOTS;
        if (index < staged) {
            if (!moveItemStackTo(stack, staged, slots.size(), true)) return ItemStack.EMPTY;
        } else if (isImplant(stack)) {
            if (!moveItemStackTo(stack, 0, staged, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.SURGERY_CHAMBER.get())
                && (surgeon == null || (surgeon.isPlanner(player) && !surgeon.isOperating()));
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (surgeon != null) surgeon.onClosed(player);
    }

    /** Packs the marks into shorts, in the order of the patient's body list. */
    private record MarkBits(SurgeryChamberBlockEntity surgeon, Player player) implements ContainerData {
        @Override
        public int get(int word) {
            Player patient = surgeon.subject();
            List<CyberwareData.Entry> entries = CyberwareManager.data(patient != null ? patient : player).entries();
            int bits = 0;
            for (int bit = 0; bit < 16; bit++) {
                int i = word * 16 + bit;
                if (i >= entries.size()) break;
                if (surgeon.isMarked(entries.get(i))) bits |= 1 << bit;
            }
            return (short) bits;
        }

        @Override
        public void set(int word, int value) {}

        @Override
        public int getCount() {
            return MARK_WORDS;
        }
    }
}
