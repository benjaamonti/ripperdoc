package com.benjaamonti.ripperdoc.npc;

import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.fabrication.Components;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/**
 * What a ripperdoc has on the table: parts, drugs, a couple of new implants and pet implants. They take
 * only scrap from the Scrapper: see {@link RipperdocPrices}.
 */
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
    public static List<ItemStack> implantPrice(ImplantItem implant) {
        return RipperdocPrices.tier(implant).salePrice();
    }

    public static void fill(MerchantOffers offers, RandomSource random) {
        offers.add(RipperdocPrices.offer(List.of(chips(2)), new ItemStack(ModItems.NEUROPOZYNE.get(), 2), 6, 5));
        offers.add(RipperdocPrices.offer(List.of(chips(2)), component(Components.CHROME_PLATING, 2), 8, 2));

        List<String> parts = new ArrayList<>(Components.ALL);
        parts.remove(Components.CHROME_PLATING);
        Collections.shuffle(parts, new java.util.Random(random.nextLong()));
        for (String part : parts.subList(0, 3)) {
            offers.add(RipperdocPrices.offer(List.of(chips(2)), component(part, 1), 8, 2));
        }

        for (Supplier<? extends Item> stock : pick(STOCK, 2, random)) {
            ImplantItem implant = (ImplantItem) stock.get();
            offers.add(RipperdocPrices.offer(implantPrice(implant), new ItemStack(implant), 1, 15));
        }
        for (Supplier<? extends Item> pet : pick(PETS, 2, random)) {
            offers.add(RipperdocPrices.offer(List.of(chips(2), new ItemStack(ModItems.BURNT_CIRCUIT.get())),
                    new ItemStack(pet.get()), 2, 10));
        }
    }

    private static ItemStack chips(int count) {
        return new ItemStack(ModItems.BROKEN_CHIP.get(), count);
    }

    /**
     * True if any trade still takes something other than scrap, or gives emeralds, as shops saved
     * before the doctors took only scrap do.
     */
    public static boolean outdated(MerchantOffers offers) {
        for (MerchantOffer offer : offers) {
            if (!RipperdocPrices.isScrap(offer.getBaseCostA())
                    || (!offer.getCostB().isEmpty() && !RipperdocPrices.isScrap(offer.getCostB()))
                    || offer.getResult().is(Items.EMERALD)) {
                return true;
            }
        }
        return false;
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
