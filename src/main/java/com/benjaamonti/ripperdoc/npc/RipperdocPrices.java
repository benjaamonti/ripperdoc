package com.benjaamonti.ripperdoc.npc;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.Essential;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.LimbTier;
import com.benjaamonti.ripperdoc.cyberware.Wear;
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
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * What a ripperdoc takes instead of money: scrap, which only the Scrapper makes, by breaking implants
 * down. The more serious the part, the rarer the scrap it costs.
 */
public final class RipperdocPrices {
    private RipperdocPrices() {}

    /** How serious a part is, from street work to the last upgrade there is. */
    public enum Tier {
        /** Small add-ons. */
        BASIC(2, 0, 0, 2, 0, 0),
        /** Everyday chrome. */
        COMMON(4, 0, 0, 3, 0, 0),
        /** Serious work. */
        ADVANCED(3, 1, 0, 2, 1, 0),
        /** Top-shelf parts. */
        PRO(0, 3, 0, 1, 2, 0),
        /** Titanium work and the heaviest implants. */
        ELITE(0, 2, 1, 1, 1, 1),
        /** Iridium work. */
        IRIDIUM(0, 0, 3, 0, 1, 2);

        private final int[] fee;
        private final int[] scrap;

        Tier(int chips, int circuits, int cores, int chipsOut, int circuitsOut, int coresOut) {
            this.fee = new int[] {chips, circuits, cores};
            this.scrap = new int[] {chipsOut, circuitsOut, coresOut};
        }

        /** What putting in a part of this tier costs, before the server's multiplier. */
        public List<ItemStack> fee() {
            return stacks(fee, 1.0);
        }

        /** What buying a new part of this tier costs: half again the fee, since the part comes with it. */
        public List<ItemStack> salePrice() {
            return stacks(fee, 1.5);
        }

        /** What the Scrapper breaks a part of this tier into. */
        public List<ItemStack> scrap() {
            return stacks(scrap, 1.0);
        }

        private Tier atLeast(Tier other) {
            return ordinal() >= other.ordinal() ? this : other;
        }
    }

    /** The three kinds of scrap, from the most common to the rarest. */
    @SuppressWarnings("unchecked")
    private static final Supplier<? extends Item>[] SCRAP = new Supplier[] {
            ModItems.BROKEN_CHIP, ModItems.BURNT_CIRCUIT, ModItems.DAMAGED_CORE};

    private static List<ItemStack> stacks(int[] counts, double factor) {
        List<ItemStack> list = new ArrayList<>();
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0) list.add(new ItemStack(SCRAP[i].get(), Mth.ceil(counts[i] * factor)));
        }
        return list;
    }

    /** True for the scrap the Scrapper makes: what ripperdocs take as payment. */
    public static boolean isScrap(ItemStack stack) {
        for (Supplier<? extends Item> scrap : SCRAP) {
            if (stack.is(scrap.get())) return true;
        }
        return false;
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
        int humanity = baseHumanity(implant);
        Tier tier = humanity <= 2 ? Tier.BASIC
                : humanity <= 5 ? Tier.COMMON
                : humanity <= 9 ? Tier.ADVANCED
                : humanity <= 14 ? Tier.PRO
                : Tier.ELITE;
        return path.contains("titanium") ? tier.atLeast(Tier.ELITE) : tier;
    }

    /** Humanity a new copy costs, so a scavenged or military-grade part costs the same as a new one. */
    private static int baseHumanity(ImplantItem implant) {
        return Math.abs(implant.humanityCost(new ItemStack(implant)));
    }

    /**
     * Whether a ripperdoc will put this in on the street: small parts only. Cyberlimbs, titanium and
     * iridium work, and anything costing more humanity than the server allows need a Surgery Chamber.
     */
    public static boolean streetInstallable(Item item) {
        if (!(item instanceof ImplantItem implant) || implant.isNatural() || isLimb(implant)) return false;
        String path = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (path.contains("titanium") || path.contains("iridium")) return false;
        return baseHumanity(implant) <= RipperdocConfig.get(RipperdocConfig.STREET_INSTALL_MAX_HUMANITY);
    }

    /** What the Scrapper breaks this implant into. A broken part gives one piece less, never none. */
    public static List<ItemStack> scrapFor(ItemStack implant) {
        List<ItemStack> scrap = tier(implant.getItem()).scrap();
        if (Wear.isBroken(implant)) {
            // Lose one of the commonest pieces, as long as something is left.
            int total = scrap.stream().mapToInt(ItemStack::getCount).sum();
            if (total > 1) {
                ItemStack first = scrap.get(0);
                first.shrink(1);
                if (first.isEmpty()) scrap.remove(0);
            }
        }
        return scrap;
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

    /** "3 × Broken Chip and 1 × Burnt Circuit", or "nothing". */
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
