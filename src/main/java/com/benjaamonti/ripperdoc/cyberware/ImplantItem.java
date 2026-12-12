package com.benjaamonti.ripperdoc.cyberware;

import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import java.util.ArrayList;
import java.util.List;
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
    public record AttributeBonus(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {}

    /** Decides whether a generator implant is producing right now. */
    @FunctionalInterface
    public interface Condition {
        boolean test(Player player, ItemStack stack);
    }

    /** Runs once per second on the server for every installed copy. */
    @FunctionalInterface
    public interface Ticker {
        void tick(ServerPlayer player, ItemStack stack, boolean powered);
    }

    private final BodySlot slot;
    private final int humanityCost;
    private final int energyUse;
    private final int energyProduction;
    private final int energyCapacity;
    private final int maxInstalled;
    private final boolean natural;
    @Nullable
    private final Essential essential;
    private final List<AttributeBonus> attributes;
    private final List<List<ResourceLocation>> requires;
    private final List<ResourceLocation> incompatible;
    @Nullable
    private final Condition producesWhen;
    @Nullable
    private final Ticker onSecond;

    protected ImplantItem(Properties properties, Builder builder) {
        super(properties);
        this.slot = builder.slot;
        this.humanityCost = builder.humanityCost;
        this.energyUse = builder.energyUse;
        this.energyProduction = builder.energyProduction;
        this.energyCapacity = builder.energyCapacity;
        this.maxInstalled = builder.maxInstalled;
        this.natural = builder.natural;
        this.essential = builder.essential;
        this.attributes = List.copyOf(builder.attributes);
        this.requires = builder.requires.stream().map(List::copyOf).toList();
        this.incompatible = List.copyOf(builder.incompatible);
        this.producesWhen = builder.producesWhen;
        this.onSecond = builder.onSecond;
    }

    public BodySlot slot() {
        return slot;
    }

    /** Humanity lost while installed. Scavenged implants cost half again as much. */
    public int humanityCost(ItemStack stack) {
        if (!isScavenged(stack) || humanityCost == 0) return humanityCost;
        int extra = (int) Math.ceil(Math.abs(humanityCost) / 2.0);
        return humanityCost > 0 ? humanityCost + extra : humanityCost - extra;
    }

    public ImplantStats stats(ItemStack stack) {
        return new ImplantStats(humanityCost(stack), energyUse, energyProduction, energyCapacity);
    }

    /** Stats right now: generators with a condition only produce while it holds. */
    public ImplantStats currentStats(Player player, ItemStack stack) {
        int production = producesWhen == null || producesWhen.test(player, stack) ? energyProduction : 0;
        return new ImplantStats(humanityCost(stack), energyUse, production, energyCapacity);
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

    public static ItemStack scavenged(ItemStack stack) {
        stack.set(ModDataComponents.SCAVENGED.get(), true);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = super.getName(stack);
        return isScavenged(stack) ? Component.translatable("ripperdoc.quality.scavenged.name", name) : name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (natural) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.natural").withStyle(ChatFormatting.GRAY));
        }
        if (isScavenged(stack)) {
            tooltip.add(Component.translatable("ripperdoc.quality.scavenged").withStyle(ChatFormatting.DARK_RED));
        }
        MutableComponent where = Component.translatable("ripperdoc.tooltip.slot", slot.displayName());
        tooltip.add(where.withStyle(ChatFormatting.GRAY));
        if (essential != null && !natural) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.replaces", essential.displayName()).withStyle(ChatFormatting.YELLOW));
        }
        int cost = humanityCost(stack);
        if (cost > 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.humanity", cost).withStyle(ChatFormatting.GOLD));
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
            MutableComponent names = Component.empty();
            for (int i = 0; i < group.size(); i++) {
                if (i > 0) names.append(Component.translatable("ripperdoc.tooltip.or"));
                names.append(BuiltInRegistries.ITEM.get(group.get(i)).getDescription());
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
        private int energyUse;
        private int energyProduction;
        private int energyCapacity;
        private int maxInstalled = 1;
        private boolean natural;
        private Essential essential;
        private final List<AttributeBonus> attributes = new ArrayList<>();
        private final List<List<ResourceLocation>> requires = new ArrayList<>();
        private final List<ResourceLocation> incompatible = new ArrayList<>();
        private Condition producesWhen;
        private Ticker onSecond;

        private Builder(BodySlot slot) {
            this.slot = slot;
        }

        public Builder humanity(int cost) {
            this.humanityCost = cost;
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

        /** Requires at least one of the given items to be installed. */
        public Builder requiresAnyOf(ResourceLocation... items) {
            this.requires.add(List.of(items));
            return this;
        }

        public Builder incompatibleWith(ResourceLocation item) {
            this.incompatible.add(item);
            return this;
        }

        public Builder producesWhen(Condition condition) {
            this.producesWhen = condition;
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
