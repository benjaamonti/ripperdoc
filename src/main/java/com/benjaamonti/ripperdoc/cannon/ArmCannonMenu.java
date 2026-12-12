package com.benjaamonti.ripperdoc.cannon;

import com.benjaamonti.ripperdoc.fabrication.SlotMenu;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModMenus;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The arm cannon's magazine. Every change is written straight back to the installed cannon. */
public class ArmCannonMenu extends SlotMenu {
    @Nullable
    private final ItemStack cannon;

    /** Client side. */
    public ArmCannonMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ArmCannon.SLOTS), null);
    }

    public ArmCannonMenu(int id, Inventory inventory, ServerPlayer player) {
        this(id, inventory, load(ArmCannon.installed(player)), ArmCannon.installed(player));
    }

    private ArmCannonMenu(int id, Inventory inventory, SimpleContainer magazine, @Nullable ItemStack cannon) {
        super(ModMenus.ARM_CANNON.get(), id);
        this.cannon = cannon;
        if (cannon != null && inventory.player instanceof ServerPlayer player) {
            magazine.addListener(container -> save(player, (SimpleContainer) container));
        }
        for (int i = 0; i < ArmCannon.SLOTS; i++) {
            addSlot(new Slot(magazine, i, 44 + i * 18, 20) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ArmCannon.isAmmo(stack);
                }
            });
        }
        addPlayerInventory(inventory, 8, 51);
    }

    private static SimpleContainer load(ItemStack cannon) {
        SimpleContainer magazine = new SimpleContainer(ArmCannon.SLOTS);
        List<ItemStack> items = ArmCannon.magazine(cannon);
        for (int i = 0; i < ArmCannon.SLOTS; i++) magazine.setItem(i, items.get(i));
        return magazine;
    }

    private void save(ServerPlayer player, SimpleContainer magazine) {
        if (cannon == null || ArmCannon.installed(player) != cannon) return;
        List<ItemStack> items = new ArrayList<>(ArmCannon.SLOTS);
        for (int i = 0; i < ArmCannon.SLOTS; i++) items.add(magazine.getItem(i));
        ArmCannon.setMagazine(cannon, items);
        player.syncData(ModAttachments.CYBERWARE);
    }

    @Override
    public boolean stillValid(Player player) {
        // Closes if the cannon is taken out while the magazine is open, so nothing is written to a stale stack.
        return cannon == null || (player.isAlive() && ArmCannon.installed(player) == cannon);
    }
}
