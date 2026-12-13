package com.benjaamonti.ripperdoc.npc;

import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** What a ripperdoc has on the table: parts, drugs, a couple of new implants and pet implants. */
public final class RipperdocTrades {
    private RipperdocTrades() {}

    /** Implants a ripperdoc may have new in stock: basic work that suits a first visit. */
    private static final List<Supplier<? extends Item>> STOCK = List.of(ModItems.CYBEREYES, ModItems.INTERNAL_BATTERY,
            ModItems.METABOLIC_GENERATOR, ModItems.SUBDERMAL_SPIKES, ModItems.BONELACING, ModItems.LIVER_FILTER,
            ModItems.SOLARSKIN, ModItems.FALL_BRACERS, ModItems.CITRATE_ENHANCEMENT, ModItems.WIRED_REFLEXES,
            ModItems.HUDJACK, ModItems.LOW_LIGHT_VISION);

    private static final List<Supplier<? extends Item>> PETS = List.of(ModItems.PET_ARMOR_PLATING, ModItems.PET_TITANIUM_JAW,
            ModItems.PET_LEG_SERVOS, ModItems.PET_NANITE_REGENERATOR);

    /** What a new implant costs to buy from a ripperdoc. */
    public static int implantPrice(ImplantItem implant) {
        return Mth.clamp(6 + implant.humanityCost(new ItemStack(implant)) * 2, 8, 40);
    }

    public static void fill(MerchantOffers offers, RandomSource random) {
        offers.add(sell(new ItemStack(ModItems.NEUROPOZYNE.get(), 2), 4, 6, 5));
        offers.add(sell(component(Components.CHROME_PLATING, 2), 3, 8, 2));

        List<String> parts = new ArrayList<>(Components.ALL);
        parts.remove(Components.CHROME_PLATING);
        Collections.shuffle(parts, new java.util.Random(random.nextLong()));
        for (String part : parts.subList(0, 3)) offers.add(sell(component(part, 1), 2 + random.nextInt(2), 8, 2));

        for (Supplier<? extends Item> stock : pick(STOCK, 2, random)) {
            ImplantItem implant = (ImplantItem) stock.get();
            offers.add(sell(new ItemStack(implant), implantPrice(implant), 1, 15));
        }
        for (Supplier<? extends Item> pet : pick(PETS, 2, random)) offers.add(sell(new ItemStack(pet.get()), 10, 2, 10));

        // They buy titanium, the metal the good work is made of.
        offers.add(new MerchantOffer(new ItemCost(ModItems.TITANIUM_INGOT.get(), 2), new ItemStack(Items.EMERALD), 12, 2, 0.05f));
    }

    private static MerchantOffer sell(ItemStack result, int emeralds, int uses, int xp) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), result, uses, xp, 0.05f);
    }

    private static ItemStack component(String name, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.get(com.benjaamonti.ripperdoc.Ripperdoc.id(name)), count);
    }

    private static <T> List<T> pick(List<T> from, int count, RandomSource random) {
        List<T> copy = new ArrayList<>(from);
        Collections.shuffle(copy, new java.util.Random(random.nextLong()));
        return copy.subList(0, Math.min(count, copy.size()));
    }
}
