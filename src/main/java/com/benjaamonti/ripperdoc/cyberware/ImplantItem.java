package com.benjaamonti.ripperdoc.cyberware;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/**
 * An item that can be installed in the body. Natural body parts are implants too, with no cost.
 */
public class ImplantItem extends Item {
    /** Requirement groups that read better as one name, like "any cybereyes", than as a list. */
    private static final Map<Set<ResourceLocation>, String> GROUP_NAMES = new ConcurrentHashMap<>();

    /** Shows the given group of requirements in tooltips under one translated name. */
    public static void nameRequirementGroup(String translationKey, ResourceLocation... items) {
        GROUP_NAMES.put(Set.of(items), translationKey);
    }

    public record AttributeBonus(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {}

    /** Decides whether a generator implant is producing right now. */
    @FunctionalInterface
    public interface Condition {
        boolean test(Player player, ItemStack stack);
    }

    /** Energy a generator implant makes right now, per second. */
    @FunctionalInterface
    public interface Producer {
        int produce(Player player, ItemStack stack);
    }

    /** Runs once per second on the server for every installed copy. {@code active} means powered and switched on. */
    @FunctionalInterface
    public interface Ticker {
        void tick(ServerPlayer player, ItemStack stack, boolean active);
    }

    private final BodySlot slot;
    private final int humanityCost;
    private final int[] humanityTotals;
    private final boolean toggleable;
    private final boolean attributesOnce;
    private final int energyUse;
    private final int energyProduction;
    private final int energyCapacity;
    private final int maxInstalled;
    private final boolean natural;
    private final boolean mounted;
    @Nullable
    private final Essential essential;
    private final List<AttributeBonus> attributes;
    private final List<List<ResourceLocation>> requires;
    private final List<ResourceLocation> incompatible;
    @Nullable
    private final Producer producer;
    @Nullable
    private final Ticker onSecond;

    protected ImplantItem(Properties properties, Builder builder) {
        super(properties);
        this.slot = builder.slot;
        this.humanityCost = builder.humanityCost;
        this.humanityTotals = builder.humanityTotals;
        this.toggleable = builder.toggleable;
        this.attributesOnce = builder.attributesOnce;
        this.energyUse = builder.energyUse;
        this.energyProduction = builder.energyProduction;
        this.energyCapacity = builder.energyCapacity;
        this.maxInstalled = builder.maxInstalled;
        this.natural = builder.natural;
        this.mounted = builder.mounted;
        this.essential = builder.essential;
        this.attributes = List.copyOf(builder.attributes);
        this.requires = builder.requires.stream().map(List::copyOf).toList();
        this.incompatible = List.copyOf(builder.incompatible);
        this.producer = builder.producer;
        this.onSecond = builder.onSecond;
    }

    public BodySlot slot() {
        return slot;
    }

    /** Humanity lost by the first installed copy. */
    public int humanityCost(ItemStack stack) {
        return humanityCost(stack, 0);
    }

    /**
     * Humanity lost by one installed copy.
     *
     * @param copy how many copies of this implant come before it in the body (0 for the first)
     */
    public int humanityCost(ItemStack stack, int copy) {
        int base = humanityCost;
        if (humanityTotals != null) {
            int i = Math.min(copy, humanityTotals.length - 1);
            base = humanityTotals[i] - (i == 0 ? 0 : humanityTotals[i - 1]);
        }
        // Scavenged implants cost half again as much.
        if (isScavenged(stack) && base != 0) {
            int extra = (int) Math.ceil(Math.abs(base) / 2.0);
            base = base > 0 ? base + extra : base - extra;
        }
        // Military-grade chrome costs a third less.
        if (isMilitaryGrade(stack) && base > 0) base -= base / 3;
        // The cyberlimb an upgrade sits in already paid for most of it.
        if (mounted && base > 0) {
            base = Math.round(base * RipperdocConfig.get(RipperdocConfig.MOUNTED_UPGRADE_HUMANITY) / 100f);
        }
        // Street work, put in by a ripperdoc without a Surgery Chamber, takes more out of you.
        if (isStreetInstalled(stack) && base > 0) {
            int percent = RipperdocConfig.get(RipperdocConfig.STREET_INSTALL_EXTRA_HUMANITY);
            if (percent > 0) base += Math.max(1, (int) Math.ceil(base * percent / 100.0));
        }
        return base;
    }

    /** Whether this upgrade is built into a cyberarm or cyberleg rather than the body. */
    public boolean isMounted() {
        return mounted;
    }

    /**
     * Stats right now. Implants switched off use no energy and make none,
     * and generators with a producer make whatever it says.
     */
    public ImplantStats currentStats(Player player, ItemStack stack, int copy) {
        int humanity = humanityCost(stack, copy);
        if (!isEnabled(stack)) return new ImplantStats(humanity, 0, 0, energyCapacity);
        int production = producer == null ? energyProduction : Math.max(0, producer.produce(player, stack));
        return new ImplantStats(humanity, energyUse, production, energyCapacity, powerPriority());
    }

    /** How soon this implant gets energy when there isn't enough for everything. */
    public int powerPriority() {
        if (essential == Essential.HEART) return ImplantStats.VITAL;
        return essential != null ? ImplantStats.ESSENTIAL : ImplantStats.NORMAL;
    }

    public void tickSecond(ServerPlayer player, ItemStack stack, boolean powered) {
        if (onSecond != null) onSecond.tick(player, stack, powered);
    }

    public int energyUse() {
        return energyUse;
    }

    public int energyProduction() {
        return energyProduction;
    }

    /** True if this implant can make energy at all. */
    public boolean producesEnergy() {
        return energyProduction > 0 || producer != null;
    }

    public int energyCapacity() {
        return energyCapacity;
    }

    /** Whether the player can switch this implant on and off. */
    public boolean isToggleable() {
        return toggleable;
    }

    /** False if the player switched the implant off. Implants that can't be switched off are always on. */
    public static boolean isEnabled(ItemStack stack) {
        return !Boolean.FALSE.equals(stack.get(ModDataComponents.ENABLED.get())) && !Wear.isBroken(stack)
                && !isJammed(stack);
    }

    /** True while a quickhack keeps the implant shut down. */
    public static boolean isJammed(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.JAMMED.get(), 0) > 0;
    }

    public static void setEnabled(ItemStack stack, boolean enabled) {
        if (enabled) stack.remove(ModDataComponents.ENABLED.get());
        else stack.set(ModDataComponents.ENABLED.get(), false);
    }

    /** How many copies of this implant can be installed at once. */
    public int maxInstalled() {
        return maxInstalled;
    }

    /** A body part the player was born with. */
    public boolean isNatural() {
        return natural;
    }

    /** The essential body part this item is (or replaces), if any. */
    @Nullable
    public Essential essential() {
        return essential;
    }

    /** True if extra copies don't add their attribute bonuses again. */
    public boolean attributesOnce() {
        return attributesOnce;
    }

    /** Attribute bonuses granted while the implant is powered. */
    public List<AttributeBonus> attributes() {
        return attributes;
    }

    /** Each group needs at least one of its items installed. */
    public List<List<ResourceLocation>> requires() {
        return requires;
    }

    /** Items that can't be installed together with this one. */
    public List<ResourceLocation> incompatible() {
        return incompatible;
    }

    public static boolean isScavenged(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.SCAVENGED.get()));
    }

    public static boolean isMilitaryGrade(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.MILITARY_GRADE.get()));
    }

    public static boolean isStreetInstalled(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.STREET_INSTALLED.get()));
    }

    /** A copy marked as put in by a ripperdoc rather than a Surgery Chamber. */
    public static ItemStack streetInstalled(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.set(ModDataComponents.STREET_INSTALLED.get(), true);
        return copy;
    }

    /** A copy without the street-work mark, for a part going in through a Surgery Chamber. */
    public static ItemStack chamberInstalled(ItemStack stack) {
        if (!isStreetInstalled(stack)) return stack;
        ItemStack copy = stack.copy();
        copy.remove(ModDataComponents.STREET_INSTALLED.get());
        return copy;
    }

    public static ItemStack militaryGrade(ItemStack stack) {
        stack.set(ModDataComponents.MILITARY_GRADE.get(), true);
        return stack;
    }

    public static ItemStack scavenged(ItemStack stack) {
        stack.set(ModDataComponents.SCAVENGED.get(), true);
        return stack;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return Wear.get(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f - 13.0f * Wear.get(stack) / Wear.MAX);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float left = 1.0f - (float) Wear.get(stack) / Wear.MAX;
        return net.minecraft.util.Mth.hsvToRgb(left / 3.0f, 1.0f, 1.0f);
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = super.getName(stack);
        if (isScavenged(stack)) return Component.translatable("ripperdoc.quality.scavenged.name", name);
        if (isMilitaryGrade(stack)) return Component.translatable("ripperdoc.quality.military_grade.name", name);
        return name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (natural) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.natural").withStyle(ChatFormatting.GRAY));
        }
        if (isScavenged(stack)) {
            tooltip.add(Component.translatable("ripperdoc.quality.scavenged").withStyle(ChatFormatting.DARK_RED));
        }
        if (isMilitaryGrade(stack)) {
            tooltip.add(Component.translatable("ripperdoc.quality.military_grade").withStyle(ChatFormatting.GOLD));
        }
        if (isStreetInstalled(stack)) {
            tooltip.add(Component.translatable("ripperdoc.quality.street_installed").withStyle(ChatFormatting.DARK_RED));
        }
        if (Wear.isIridium(stack) && !isNatural() && essential() == null) {
            tooltip.add(Component.translatable("ripperdoc.wear.iridium").withStyle(ChatFormatting.AQUA));
        }
        if (Wear.isBroken(stack)) {
            tooltip.add(Component.translatable("ripperdoc.wear.broken").withStyle(ChatFormatting.RED));
        } else if (Wear.get(stack) > 0) {
            tooltip.add(Component.translatable("ripperdoc.wear.worn", Wear.get(stack) * 100 / Wear.MAX).withStyle(ChatFormatting.GRAY));
        }
        if (toggleable) {
            tooltip.add(Component.translatable(isEnabled(stack) ? "ripperdoc.tooltip.enabled" : "ripperdoc.tooltip.disabled")
                    .withStyle(isEnabled(stack) ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        MutableComponent where = Component.translatable("ripperdoc.tooltip.slot", slot.displayName());
        tooltip.add(where.withStyle(ChatFormatting.GRAY));
        if (essential != null && !natural) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.replaces", essential.displayName()).withStyle(ChatFormatting.YELLOW));
        }
        int cost = humanityCost(stack);
        if (humanityTotals != null && humanityTotals.length > 1) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.humanity_stacked", humanityCost(stack, 0), humanityCost(stack, 1))
                    .withStyle(ChatFormatting.GOLD));
        } else if (cost > 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.humanity", cost).withStyle(ChatFormatting.GOLD));
        } else if (mounted && humanityCost > 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.mounted").withStyle(ChatFormatting.GOLD));
        } else if (cost < 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.humanity_gain", -cost).withStyle(ChatFormatting.GREEN));
        }
        if (energyUse > 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.energy_use", energyUse).withStyle(ChatFormatting.AQUA));
        }
        if (energyProduction > 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.energy_production", energyProduction).withStyle(ChatFormatting.AQUA));
        }
        if (energyCapacity > 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.energy_capacity", energyCapacity).withStyle(ChatFormatting.AQUA));
        }
        if (maxInstalled > 1) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.max_installed", maxInstalled).withStyle(ChatFormatting.DARK_GRAY));
        }
        for (List<ResourceLocation> group : requires) {
            String groupName = GROUP_NAMES.get(Set.copyOf(group));
            if (groupName != null) {
                tooltip.add(Component.translatable("ripperdoc.tooltip.requires", Component.translatable(groupName))
                        .withStyle(ChatFormatting.RED));
                continue;
            }
            MutableComponent names = Component.empty();
            for (int i = 0; i < group.size(); i++) {
                if (i > 0) names.append(Component.translatable("ripperdoc.tooltip.or"));
                names.append(Component.translatable(BuiltInRegistries.ITEM.get(group.get(i)).getDescriptionId()));
            }
            tooltip.add(Component.translatable("ripperdoc.tooltip.requires", names).withStyle(ChatFormatting.RED));
        }
        String key = getDescriptionId() + ".desc";
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }

    public static Builder builder(BodySlot slot) {
        return new Builder(slot);
    }

    public static final class Builder {
        private final BodySlot slot;
        private int humanityCost;
        private int[] humanityTotals;
        private boolean toggleable;
        private boolean attributesOnce;
        private int energyUse;
        private int energyProduction;
        private int energyCapacity;
        private int maxInstalled = 1;
        private boolean natural;
        private boolean mounted;
        private Essential essential;
        private final List<AttributeBonus> attributes = new ArrayList<>();
        private final List<List<ResourceLocation>> requires = new ArrayList<>();
        private final List<ResourceLocation> incompatible = new ArrayList<>();
        private Producer producer;
        private Ticker onSecond;

        private Builder(BodySlot slot) {
            this.slot = slot;
        }

        public Builder humanity(int cost) {
            this.humanityCost = cost;
            return this;
        }

        /**
         * Humanity lost in total with 1, 2, 3... copies installed, like the original's stacked implants.
         * Each copy costs the difference from the previous total. Also sets how many copies fit.
         */
        public Builder humanityTotals(int... totals) {
            this.humanityTotals = totals.clone();
            this.humanityCost = totals[0];
            this.maxInstalled = totals.length;
            return this;
        }

        /** Lets the player switch the implant on and off. */
        public Builder toggleable() {
            this.toggleable = true;
            return this;
        }

        /** Only the first working copy grants the attribute bonuses. */
        public Builder attributesOnce() {
            this.attributesOnce = true;
            return this;
        }

        public Builder energyUse(int perSecond) {
            this.energyUse = perSecond;
            return this;
        }

        public Builder energyProduction(int perSecond) {
            this.energyProduction = perSecond;
            return this;
        }

        public Builder energyCapacity(int capacity) {
            this.energyCapacity = capacity;
            return this;
        }

        public Builder maxInstalled(int max) {
            this.maxInstalled = max;
            return this;
        }

        public Builder natural() {
            this.natural = true;
            return this;
        }

        public Builder essential(Essential essential) {
            this.essential = essential;
            return this;
        }

        public Builder attribute(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
            this.attributes.add(new AttributeBonus(attribute, amount, operation));
            return this;
        }

        /**
         * Built into one of the given cyberlimbs, which must be installed. Costs only part of its
         * humanity, as the server config says.
         */
        public Builder mountedIn(ResourceLocation... limbs) {
            this.mounted = true;
            return requiresAnyOf(limbs);
        }

        /** Requires at least one of the given items to be installed. */
        public Builder requiresAnyOf(ResourceLocation... items) {
            this.requires.add(List.of(items));
            return this;
        }

        public Builder incompatibleWith(ResourceLocation item) {
            this.incompatible.add(item);
            return this;
        }

        /** Only makes its energy production while the condition holds. */
        public Builder producesWhen(Condition condition) {
            this.producer = (player, stack) -> condition.test(player, stack) ? energyProduction : 0;
            return this;
        }

        /** Makes a variable amount of energy, worked out every second. */
        public Builder producer(Producer producer) {
            this.producer = producer;
            return this;
        }

        public Builder onSecond(Ticker ticker) {
            this.onSecond = ticker;
            return this;
        }

        public ImplantItem build(Properties properties) {
            return new ImplantItem(properties, this);
        }
    }
}
