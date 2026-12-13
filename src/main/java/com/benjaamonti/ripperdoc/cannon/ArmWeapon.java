package com.benjaamonti.ripperdoc.cannon;

import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.implant.Cooldowns;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModItems;
import com.benjaamonti.ripperdoc.registry.ModTags;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.jetbrains.annotations.Nullable;

/**
 * The ranged weapons built into a cyberarm that load from a magazine: the arm cannon and the arm machine
 * gun. They can't be installed together. Both keep a magazine of five slots on the installed implant,
 * fire the selected slot, and share one recharge timer, {@link #SHOT}.
 */
public enum ArmWeapon {
    CANNON(ModItems.ARM_CANNON, ModTags.ARM_CANNON_AMMO),
    MACHINE_GUN(ModItems.ARM_MACHINE_GUN, ModTags.MACHINE_GUN_AMMO);

    public static final int SLOTS = 5;
    /** The cooldown name, kept on the implant through {@link Cooldowns}. */
    public static final String SHOT = "shot";

    private final Supplier<? extends Item> item;
    private final TagKey<Item> ammo;

    ArmWeapon(Supplier<? extends Item> item, TagKey<Item> ammo) {
        this.item = item;
        this.ammo = ammo;
    }

    public Supplier<? extends Item> item() {
        return item;
    }

    public boolean isAmmo(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ammo);
    }

    /** The installed implant, or empty. */
    public ItemStack installed(Player player) {
        CyberwareData data = CyberwareManager.data(player);
        return data.isInitialized() ? data.findInstalled(item.get()) : ItemStack.EMPTY;
    }

    public boolean isActive(Player player) {
        return Implants.isActive(player, item);
    }

    /** The weapon this player has installed, or null. */
    @Nullable
    public static ArmWeapon of(Player player) {
        for (ArmWeapon weapon : values()) {
            if (!weapon.installed(player).isEmpty()) return weapon;
        }
        return null;
    }

    public static NonNullList<ItemStack> magazine(ItemStack weapon) {
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        weapon.getOrDefault(ModDataComponents.ARM_CANNON_MAGAZINE.get(), ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    /** Writes the magazine back to the implant, dropping anything this weapon can't fire. */
    public void setMagazine(ItemStack weapon, List<ItemStack> items) {
        List<ItemStack> kept = new ArrayList<>(SLOTS);
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = i < items.size() ? items.get(i) : ItemStack.EMPTY;
            kept.add(isAmmo(stack) ? stack.copy() : ItemStack.EMPTY);
        }
        if (kept.stream().allMatch(ItemStack::isEmpty)) weapon.remove(ModDataComponents.ARM_CANNON_MAGAZINE.get());
        else weapon.set(ModDataComponents.ARM_CANNON_MAGAZINE.get(), ItemContainerContents.fromItems(kept));
    }

    /**
     * Writes the magazine back after a shot. Unlike {@link #setMagazine} it keeps whatever is already
     * there, such as arrows left in an arm cannon from before it stopped taking them, so they can still
     * be taken out.
     */
    static void storeMagazine(ItemStack weapon, List<ItemStack> items) {
        if (items.stream().allMatch(ItemStack::isEmpty)) weapon.remove(ModDataComponents.ARM_CANNON_MAGAZINE.get());
        else weapon.set(ModDataComponents.ARM_CANNON_MAGAZINE.get(), ItemContainerContents.fromItems(items));
    }

    public static int selected(ItemStack weapon) {
        int slot = weapon.getOrDefault(ModDataComponents.ARM_CANNON_SELECTED.get(), 0);
        return slot >= 0 && slot < SLOTS ? slot : 0;
    }

    /** The ammo the weapon would fire next, or empty. */
    public static ItemStack selectedAmmo(ItemStack weapon) {
        return weapon.isEmpty() ? ItemStack.EMPTY : magazine(weapon).get(selected(weapon));
    }

    /** Game time when the weapon can fire again. */
    public static long readyAt(ItemStack weapon) {
        return Cooldowns.readyAt(weapon, SHOT);
    }

    /** Moves the selection to the next loaded slot and says what it is. */
    public static void cycle(ServerPlayer player) {
        ArmWeapon weapon = of(player);
        if (weapon == null) return;
        ItemStack stack = weapon.installed(player);
        NonNullList<ItemStack> items = magazine(stack);
        int start = selected(stack);
        int next = start;
        for (int step = 1; step <= SLOTS; step++) {
            int slot = (start + step) % SLOTS;
            if (!items.get(slot).isEmpty()) {
                next = slot;
                break;
            }
        }
        stack.set(ModDataComponents.ARM_CANNON_SELECTED.get(), next);
        player.syncData(ModAttachments.CYBERWARE);
        ItemStack ammo = items.get(next);
        player.displayClientMessage(ammo.isEmpty()
                ? Component.translatable("ripperdoc.arm_cannon.empty")
                : Component.translatable("ripperdoc.arm_cannon.selected", stack.getHoverName(), ammo.getHoverName(), ammo.getCount()), true);
    }

    public static void openMagazine(ServerPlayer player) {
        ArmWeapon weapon = of(player);
        if (weapon == null) return;
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> new ArmCannonMenu(id, inventory, (ServerPlayer) p),
                weapon.installed(player).getHoverName()));
    }
}
