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

/** The magazine of the arm cannon or the arm machine gun. Every change is written straight back to the installed implant. */
public class ArmCannonMenu extends SlotMenu {
    @Nullable
    private final ItemStack cannon;
    @Nullable
    private final ArmWeapon weapon;

    /** Client side. */
    public ArmCannonMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ArmWeapon.SLOTS), null, ArmWeapon.of(inventory.player));
    }

    public ArmCannonMenu(int id, Inventory inventory, ServerPlayer player) {
        this(id, inventory, ArmWeapon.of(player), player);
    }

    private ArmCannonMenu(int id, Inventory inventory, @Nullable ArmWeapon weapon, ServerPlayer player) {
        this(id, inventory, load(weapon == null ? ItemStack.EMPTY : weapon.installed(player)),
                weapon == null ? null : weapon.installed(player), weapon);
    }

    private ArmCannonMenu(int id, Inventory inventory, SimpleContainer magazine, @Nullable ItemStack cannon, @Nullable ArmWeapon weapon) {
        super(ModMenus.ARM_CANNON.get(), id);
        this.cannon = cannon;
        this.weapon = weapon;
        if (cannon != null && inventory.player instanceof ServerPlayer player) {
            if (magazine instanceof Magazine tracked) tracked.onChange = () -> save(player, magazine);
        }
        for (int i = 0; i < ArmWeapon.SLOTS; i++) {
            addSlot(new Slot(magazine, i, 44 + i * 18, 20) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return weapon != null && weapon.isAmmo(stack);
                }
            });
        }
        addPlayerInventory(inventory, 8, 51);
    }

    private static SimpleContainer load(ItemStack cannon) {
        SimpleContainer magazine = new Magazine();
        List<ItemStack> items = ArmWeapon.magazine(cannon);
        for (int i = 0; i < ArmWeapon.SLOTS; i++) magazine.setItem(i, items.get(i));
        return magazine;
    }

    private void save(ServerPlayer player, SimpleContainer magazine) {
        if (cannon == null || weapon == null || weapon.installed(player) != cannon) return;
        List<ItemStack> items = new ArrayList<>(ArmWeapon.SLOTS);
        for (int i = 0; i < ArmWeapon.SLOTS; i++) items.add(magazine.getItem(i));
        ArmWeapon.storeMagazine(cannon, items);
        player.syncData(ModAttachments.CYBERWARE);
    }

    @Override
    public boolean stillValid(Player player) {
        // Closes if the cannon is taken out while the magazine is open, so nothing is written to a stale stack.
        return cannon == null || (player.isAlive() && weapon != null && weapon.installed(player) == cannon);
    }

    /** Tells the menu about every change, so it can be written back to the implant. */
    private static final class Magazine extends SimpleContainer {
        private Runnable onChange = () -> {};

        Magazine() {
            super(ArmWeapon.SLOTS);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            onChange.run();
        }
    }
}
