package com.benjaamonti.ripperdoc.entity;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import com.benjaamonti.ripperdoc.implant.ArmUpgrades;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/** What the implanted mobs share: their implant list, its stat bonuses, saving it and dropping a part. */
public final class ChromedMobs {
    private ChromedMobs() {}

    @SafeVarargs
    public static List<ItemStack> stacks(Supplier<? extends Item>... items) {
        List<ItemStack> list = new ArrayList<>();
        for (Supplier<? extends Item> item : items) list.add(new ItemStack(item.get()));
        return list;
    }

    /** Applies the stat bonuses of each implant, once. */
    public static void applyBonuses(LivingEntity mob, List<ItemStack> implants, String prefix) {
        for (int i = 0; i < implants.size(); i++) {
            if (!(implants.get(i).getItem() instanceof ImplantItem implant)) continue;
            List<ImplantItem.AttributeBonus> bonuses = implant.attributes();
            for (int j = 0; j < bonuses.size(); j++) {
                ImplantItem.AttributeBonus bonus = bonuses.get(j);
                addModifier(mob, bonus.attribute(), prefix + "/implant/" + i + "/" + j, bonus.amount(), bonus.operation());
            }
        }
    }

    public static void addModifier(LivingEntity mob, Holder<Attribute> attribute, String name, double amount,
                                   AttributeModifier.Operation operation) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null && !instance.hasModifier(Ripperdoc.id(name))) {
            instance.addPermanentModifier(new AttributeModifier(Ripperdoc.id(name), amount, operation));
        }
    }

    //? if >=26.3 {
    /*public static void save(net.minecraft.world.level.storage.ValueOutput tag, String key, List<ItemStack> implants, HolderLookup.Provider registries) {
        tag.store(key, ItemStack.CODEC.listOf(), implants.stream().filter(stack -> !stack.isEmpty()).toList());
    }

    public static List<ItemStack> load(net.minecraft.world.level.storage.ValueInput tag, String key, HolderLookup.Provider registries) {
        return new ArrayList<>(tag.read(key, ItemStack.CODEC.listOf()).orElse(List.of()));
    }
    *///?} else {
    public static void save(CompoundTag tag, String key, List<ItemStack> implants, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (ItemStack stack : implants) {
            if (!stack.isEmpty()) list.add(stack.save(registries));
        }
        tag.put(key, list);
    }

    public static List<ItemStack> load(CompoundTag tag, String key, HolderLookup.Provider registries) {
        List<ItemStack> implants = new ArrayList<>();
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack.parse(registries, list.getCompound(i)).ifPresent(implants::add);
        }
        return implants;
    }
    //?}

    /** The chance, in percent, that a killed implanted mob drops a part: the config, looting and a ripper claw. */
    public static double dropChance(LivingEntity mob, DamageSource source) {
        return Math.min(100.0, RipperdocConfig.CYBERZOMBIE_DROP_CHANCE.get() + looting(mob, source) * 5.0
                + ArmUpgrades.salvageBonus(source.getEntity()));
    }

    /**
     * What a killed implanted mob drops: maybe one of its implants (see {@link #dropChance}) and, at a
     * much lower chance each, any of the others too. All of them come scavenged and worn.
     */
    public static void dropScavenged(LivingEntity mob, List<ItemStack> implants, DamageSource source, RandomSource random) {
        List<ItemStack> droppable = implants.stream().filter(ChromedMobs::isDroppable).toList();
        if (droppable.isEmpty()) return;
        int main = -1;
        if (random.nextDouble() * 100.0 < dropChance(mob, source)) {
            main = random.nextInt(droppable.size());
            mob.spawnAtLocation(salvage(droppable.get(main).copyWithCount(1), random));
        }
        double extra = extraDropChance(mob, source);
        for (int i = 0; i < droppable.size(); i++) {
            if (i != main && random.nextDouble() * 100.0 < extra) {
                mob.spawnAtLocation(salvage(droppable.get(i).copyWithCount(1), random));
            }
        }
    }

    /** Only the low extra chance for each implant, for mobs whose main drop is something else. */
    public static void dropExtras(LivingEntity mob, List<ItemStack> implants, DamageSource source, RandomSource random) {
        double extra = extraDropChance(mob, source);
        for (ItemStack stack : implants) {
            if (isDroppable(stack) && random.nextDouble() * 100.0 < extra) {
                mob.spawnAtLocation(salvage(stack.copyWithCount(1), random));
            }
        }
    }

    /** The chance, in percent, that each implant beyond the main drop comes off too: the config plus 1 per looting level. */
    public static double extraDropChance(LivingEntity mob, DamageSource source) {
        return Math.min(100.0, RipperdocConfig.EXTRA_IMPLANT_DROP_CHANCE.get() + looting(mob, source));
    }

    public static int looting(LivingEntity mob, DamageSource source) {
        if (!(source.getEntity() instanceof LivingEntity killer)) return 0;
        return EnchantmentHelper.getEnchantmentLevel(mob.level().registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), killer);
    }

    /** Implants a player could use: not the natural parts. Pet implants count too. */
    public static boolean isDroppable(ItemStack stack) {
        return stack.getItem() instanceof ImplantItem implant ? !implant.isNatural()
                : stack.getItem() instanceof com.benjaamonti.ripperdoc.pet.PetImplantItem;
    }

    /**
     * An implant pulled out of a dead mob: scavenged and, unless the server turned it off, worn
     * between 40% and fully, with a third of them broken outright.
     */
    public static ItemStack salvage(ItemStack stack, RandomSource random) {
        if (!(stack.getItem() instanceof ImplantItem)) return stack;
        ImplantItem.scavenged(stack);
        if (RipperdocConfig.WORN_DROPS.getAsBoolean() && Wear.canWear(stack)) {
            Wear.set(stack, random.nextInt(3) == 0 ? Wear.MAX : Wear.MAX * 2 / 5 + random.nextInt(Wear.MAX * 3 / 5));
        }
        return stack;
    }
}
