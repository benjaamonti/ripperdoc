package com.benjaamonti.ripperdoc.npc;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * What a ripperdoc takes instead of money: metal for the work and something taken off a kill.
 * The more serious the part, the harder both are to come by.
 */
public final class RipperdocPrices {
    private RipperdocPrices() {}

    /** How serious a part is, from street work to the last upgrade there is. */
    public enum Tier {
        /** Small add-ons: copper and bones. */
        BASIC(() -> Items.COPPER_INGOT, 6, () -> Items.BONE, 4),
        /** Everyday chrome: iron and spider eyes. */
        COMMON(() -> Items.IRON_INGOT, 4, () -> Items.SPIDER_EYE, 3),
        /** Serious work: gold and gunpowder. */
        ADVANCED(() -> Items.GOLD_INGOT, 3, () -> Items.GUNPOWDER, 4),
        /** Top-shelf parts: a diamond and ender pearls. */
        PRO(() -> Items.DIAMOND, 1, () -> Items.ENDER_PEARL, 2),
        /** Titanium work and the heaviest implants: titanium and blaze rods. */
        ELITE(ModItems.TITANIUM_INGOT, 3, () -> Items.BLAZE_ROD, 2),
        /** Iridium work: an iridium ingot and a ghast tear. */
        IRIDIUM(ModItems.IRIDIUM_INGOT, 1, () -> Items.GHAST_TEAR, 1);

        private final Supplier<? extends Item> metal;
        private final int metalCount;
        private final Supplier<? extends Item> trophy;
        private final int trophyCount;

        Tier(Supplier<? extends Item> metal, int metalCount, Supplier<? extends Item> trophy, int trophyCount) {
            this.metal = metal;
            this.metalCount = metalCount;
            this.trophy = trophy;
            this.trophyCount = trophyCount;
        }

        /** What putting in a part of this tier costs, before the server's multiplier. */
        public List<ItemStack> fee() {
            return List.of(new ItemStack(metal.get(), metalCount), new ItemStack(trophy.get(), trophyCount));
        }

        /** What buying a new part of this tier costs: half again the fee, since the part comes with it. */
        public List<ItemStack> salePrice() {
            return List.of(new ItemStack(metal.get(), Mth.ceil(metalCount * 1.5)),
                    new ItemStack(trophy.get(), Mth.ceil(trophyCount * 1.5)));
        }

        private Tier atLeast(Tier other) {
            return ordinal() >= other.ordinal() ? this : other;
        }
    }

    /** How serious an implant is: its humanity cost, raised to the metal it's made of. */
    public static Tier tier(Item item) {
        if (!(item instanceof ImplantItem implant)) return Tier.BASIC;
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (path.contains("iridium")) return Tier.IRIDIUM;
        if (isLimb(implant)) {
            // Better limbs cost less humanity, so they go by what they're built from.
            return switch (LimbTier.of(item)) {
                case COPPER -> Tier.COMMON;
                case IRON -> Tier.ADVANCED;
                case TITANIUM -> Tier.ELITE;
                case IRIDIUM -> Tier.IRIDIUM;
            };
        }
        // Base cost, so a scavenged or military-grade part costs the same as a new one.
        int humanity = Math.abs(implant.humanityCost(new ItemStack(item)));
        Tier tier = humanity <= 2 ? Tier.BASIC
                : humanity <= 5 ? Tier.COMMON
                : humanity <= 9 ? Tier.ADVANCED
                : humanity <= 14 ? Tier.PRO
                : Tier.ELITE;
        return path.contains("titanium") ? tier.atLeast(Tier.ELITE) : tier;
    }

    private static boolean isLimb(ImplantItem implant) {
        Essential essential = implant.essential();
        return essential == Essential.LEFT_ARM || essential == Essential.RIGHT_ARM
                || essential == Essential.LEFT_LEG || essential == Essential.RIGHT_LEG;
    }

    /** What a ripperdoc charges to put this in, after the server's multiplier. Empty means free. */
    public static List<ItemStack> installFee(ItemStack implant) {
        if (!(implant.getItem() instanceof ImplantItem)) return List.of();
        double multiplier = RipperdocConfig.RIPPERDOC_PRICE_MULTIPLIER.get();
        if (multiplier <= 0) return List.of();
        List<ItemStack> fee = new ArrayList<>();
        for (ItemStack cost : tier(implant.getItem()).fee()) {
            fee.add(cost.copyWithCount(Mth.clamp((int) Math.round(cost.getCount() * multiplier), 1, 64)));
        }
        return fee;
    }

    /** A trade that takes one or two stacks for {@code result}. */
    public static MerchantOffer offer(List<ItemStack> price, ItemStack result, int uses, int xp) {
        ItemCost first = cost(price.get(0));
        Optional<ItemCost> second = price.size() > 1 ? Optional.of(cost(price.get(1))) : Optional.empty();
        return new MerchantOffer(first, second, result, uses, xp, 0.05f);
    }

    private static ItemCost cost(ItemStack stack) {
        return new ItemCost(stack.getItem(), stack.getCount());
    }

    /** How many of {@code item} the player carries. */
    public static int have(Player player, Item item) {
        return player.getInventory().countItem(item);
    }

    public static boolean canPay(Player player, List<ItemStack> price) {
        for (ItemStack cost : price) {
            if (have(player, cost.getItem()) < cost.getCount()) return false;
        }
        return true;
    }

    /** Takes the price out of the player's inventory. Check {@link #canPay} first. */
    public static void pay(Player player, List<ItemStack> price) {
        for (ItemStack cost : price) {
            Item item = cost.getItem();
            //? if >=26.3 {
            /*player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), false, cost.getCount(),
                    player.inventoryMenu.getCraftSlots());
            *///?} else {
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), cost.getCount(),
                    player.inventoryMenu.getCraftSlots());
            //?}
        }
    }

    /** "6 Copper Ingot and 4 Bone", or "nothing". */
    public static Component describe(List<ItemStack> price) {
        if (price.isEmpty()) return Component.translatable("ripperdoc.npc.price.free");
        MutableComponent text = Component.empty();
        for (int i = 0; i < price.size(); i++) {
            if (i > 0) text.append(Component.translatable("ripperdoc.npc.price.and"));
            ItemStack cost = price.get(i);
            text.append(Component.translatable("ripperdoc.npc.price.item", cost.getCount(), cost.getHoverName()));
        }
        return text;
    }
}
