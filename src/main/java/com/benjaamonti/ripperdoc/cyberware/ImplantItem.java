package com.benjaamonti.ripperdoc.cyberware;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * An item that can be installed in a body slot.
 */
public class ImplantItem extends Item {
    public record AttributeBonus(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {}

    private final BodySlot slot;
    private final ImplantStats stats;
    private final int maxInstalled;
    private final List<AttributeBonus> attributes;
    private final List<ResourceLocation> requires;
    private final List<ResourceLocation> incompatible;

    protected ImplantItem(Properties properties, Builder builder) {
        super(properties);
        this.slot = builder.slot;
        this.stats = new ImplantStats(builder.humanityCost, builder.energyUse, builder.energyProduction, builder.energyCapacity);
        this.maxInstalled = builder.maxInstalled;
        this.attributes = List.copyOf(builder.attributes);
        this.requires = List.copyOf(builder.requires);
        this.incompatible = List.copyOf(builder.incompatible);
    }

    public BodySlot slot() {
        return slot;
    }

    public ImplantStats stats() {
        return stats;
    }

    /** How many copies of this implant can be installed at once. */
    public int maxInstalled() {
        return maxInstalled;
    }

    /** Attribute bonuses granted while the implant is powered. */
    public List<AttributeBonus> attributes() {
        return attributes;
    }

    /** Items that must already be installed for this one to be accepted. */
    public List<ResourceLocation> requires() {
        return requires;
    }

    /** Items that can't be installed together with this one. */
    public List<ResourceLocation> incompatible() {
        return incompatible;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("ripperdoc.tooltip.slot", slot.displayName()).withStyle(ChatFormatting.GRAY));
        if (stats.humanityCost() != 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.humanity", stats.humanityCost()).withStyle(ChatFormatting.GOLD));
        }
        if (stats.energyUse() > 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.energy_use", stats.energyUse()).withStyle(ChatFormatting.AQUA));
        }
        if (stats.energyProduction() > 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.energy_production", stats.energyProduction()).withStyle(ChatFormatting.AQUA));
        }
        if (stats.energyCapacity() > 0) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.energy_capacity", stats.energyCapacity()).withStyle(ChatFormatting.AQUA));
        }
        if (maxInstalled > 1) {
            tooltip.add(Component.translatable("ripperdoc.tooltip.max_installed", maxInstalled).withStyle(ChatFormatting.DARK_GRAY));
        }
        for (ResourceLocation id : requires) {
            Item item = BuiltInRegistries.ITEM.get(id);
            tooltip.add(Component.translatable("ripperdoc.tooltip.requires", item.getDescription()).withStyle(ChatFormatting.RED));
        }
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
        private final List<AttributeBonus> attributes = new ArrayList<>();
        private final List<ResourceLocation> requires = new ArrayList<>();
        private final List<ResourceLocation> incompatible = new ArrayList<>();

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

        public Builder attribute(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
            this.attributes.add(new AttributeBonus(attribute, amount, operation));
            return this;
        }

        public Builder requires(ResourceLocation item) {
            this.requires.add(item);
            return this;
        }

        public Builder incompatibleWith(ResourceLocation item) {
            this.incompatible.add(item);
            return this;
        }

        public ImplantItem build(Properties properties) {
            return new ImplantItem(properties, this);
        }
    }
}
