package com.benjaamonti.ripperdoc.cyberware;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Server-side rules for installing cyberware and keeping the body running.
 */
public final class CyberwareManager {
    private CyberwareManager() {}

    /** Seconds of {@link #startEmergencyPower emergency power} after respawning. */
    public static final int EMERGENCY_POWER_SECONDS = 60;

    public enum InstallResult {
        SUCCESS,
        NOT_AN_IMPLANT,
        DISABLED,
        SLOT_FULL,
        LIMIT_REACHED,
        MISSING_REQUIREMENT,
        INCOMPATIBLE,
        ESSENTIAL_OCCUPIED;

        public Component message() {
            return Component.translatable("ripperdoc.install." + name().toLowerCase());
        }
    }

    public enum RemoveResult {
        SUCCESS,
        NOTHING_THERE,
        REQUIRED_BY_OTHER;

        public Component message() {
            return Component.translatable("ripperdoc.remove." + name().toLowerCase());
        }
    }

    public record Removal(RemoveResult result, ItemStack stack) {}

    /** Result of an install; {@code replaced} is the essential part taken out to make room, if any. */
    public record Installation(InstallResult result, ItemStack replaced) {}

    public static CyberwareData data(Player player) {
        return player.getData(ModAttachments.CYBERWARE);
    }

    /** Gives a player their natural body parts the first time their body is touched. */
    public static CyberwareData ensureInitialized(Player player) {
        CyberwareData data = data(player);
        if (!data.isInitialized()) {
            for (Essential essential : Essential.values()) {
                if (data.findEssential(essential) == null) {
                    data.add(essential.slot(), new ItemStack(ModItems.naturalPart(essential)));
                }
            }
            data.setInitialized();
        }
        return data;
    }

    // ---- Installing and removing ----

    /**
     * @param replaceEssential if true, an essential part already filling the same role doesn't block the install
     */
    public static InstallResult canInstall(CyberwareData data, ItemStack stack, boolean replaceEssential) {
        if (!(stack.getItem() instanceof ImplantItem implant)) return InstallResult.NOT_AN_IMPLANT;
        if (isDisabled(implant)) return InstallResult.DISABLED;

        CyberwareData.Entry occupant = implant.essential() == null ? null : data.findEssential(implant.essential());
        if (occupant != null && !replaceEssential) return InstallResult.ESSENTIAL_OCCUPIED;

        int inSlot = data.get(implant.slot()).size() - (occupant != null && occupant.slot() == implant.slot() ? 1 : 0);
        if (inSlot >= data.slotCapacity()) return InstallResult.SLOT_FULL;
        if (data.countInstalled(implant) >= implant.maxInstalled()) return InstallResult.LIMIT_REACHED;
        if (!requirementsMet(data, implant)) return InstallResult.MISSING_REQUIREMENT;
        for (CyberwareData.Entry entry : data.entries()) {
            if (entry != occupant && conflicts(implant, entry.stack().getItem())) return InstallResult.INCOMPATIBLE;
        }
        return InstallResult.SUCCESS;
    }

    /** True if every implant this one needs is in the body. */
    public static boolean requirementsMet(CyberwareData data, ImplantItem implant) {
        for (List<ResourceLocation> group : implant.requires()) {
            boolean satisfied = false;
            for (ResourceLocation id : group) {
                if (data.countInstalled(BuiltInRegistries.ITEM.get(id)) > 0) {
                    satisfied = true;
                    break;
                }
            }
            if (!satisfied) return false;
        }
        return true;
    }

    public static InstallResult install(ServerPlayer player, ItemStack stack) {
        return install(player, stack, false).result();
    }

    public static Installation install(ServerPlayer player, ItemStack stack, boolean replaceEssential) {
        CyberwareData data = ensureInitialized(player);
        InstallResult result = canInstall(data, stack, replaceEssential);
        if (result != InstallResult.SUCCESS) return new Installation(result, ItemStack.EMPTY);

        ImplantItem implant = (ImplantItem) stack.getItem();
        ItemStack replaced = ItemStack.EMPTY;
        if (implant.essential() != null) {
            CyberwareData.Entry occupant = data.findEssential(implant.essential());
            if (occupant != null) replaced = data.remove(occupant.slot(), occupant.index());
        }
        data.add(implant.slot(), stack);
        refresh(player);
        return new Installation(result, replaced);
    }

    /** True if removing this entry would leave another implant without something it requires. */
    public static boolean isRequiredByOthers(CyberwareData data, Item item) {
        if (data.countInstalled(item) > 1) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        for (CyberwareData.Entry entry : data.entries()) {
            if (!(entry.stack().getItem() instanceof ImplantItem other)) continue;
            for (List<ResourceLocation> group : other.requires()) {
                if (!group.contains(id)) continue;
                boolean otherwiseSatisfied = false;
                for (ResourceLocation alternative : group) {
                    if (!alternative.equals(id) && data.countInstalled(BuiltInRegistries.ITEM.get(alternative)) > 0) {
                        otherwiseSatisfied = true;
                        break;
                    }
                }
                if (!otherwiseSatisfied) return true;
            }
        }
        return false;
    }

    public static Removal remove(ServerPlayer player, BodySlot slot, int index) {
        CyberwareData data = ensureInitialized(player);
        List<ItemStack> inSlot = data.get(slot);
        if (index < 0 || index >= inSlot.size()) return new Removal(RemoveResult.NOTHING_THERE, ItemStack.EMPTY);
        if (isRequiredByOthers(data, inSlot.get(index).getItem())) return new Removal(RemoveResult.REQUIRED_BY_OTHER, ItemStack.EMPTY);

        ItemStack removed = data.remove(slot, index);
        refresh(player);
        return new Removal(RemoveResult.SUCCESS, removed);
    }

    /** Removes all cyberware and gives back the natural body parts. Returns the cyberware taken out. */
    public static List<ItemStack> clear(ServerPlayer player) {
        CyberwareData data = ensureInitialized(player);
        List<ItemStack> removed = new ArrayList<>();
        for (CyberwareData.Entry entry : data.entries()) {
            if (!(entry.stack().getItem() instanceof ImplantItem implant) || !implant.isNatural()) removed.add(entry.stack());
        }
        data.clear();
        for (Essential essential : Essential.values()) {
            data.add(essential.slot(), new ItemStack(ModItems.naturalPart(essential)));
        }
        refresh(player);
        return removed;
    }

    /**
     * Puts a body planned by {@link com.benjaamonti.ripperdoc.surgery.SurgeryPlan} in place and hands
     * the player whatever came out of it. Used by the surgery chamber and by ripperdocs.
     */
    public static void applySurgery(ServerPlayer player, CyberwareData body, List<ItemStack> givenBack) {
        ensureInitialized(player).setInstalledFrom(body);
        refresh(player);
        for (ItemStack stack : givenBack) {
            ItemStack copy = stack.copy();
            if (!copy.isEmpty() && !player.getInventory().add(copy)) player.drop(copy, false);
        }
    }

    // ---- Updating ----

    /**
     * Recomputes power, humanity and attribute bonuses right away, without spending energy.
     * Call after the installed implants change, or when the player entity is recreated.
     */
    public static void refresh(ServerPlayer player) {
        CyberwareData data = ensureInitialized(player);
        List<CyberwareData.Entry> entries = data.entries();
        List<ImplantStats> stats = statsOf(player, entries);
        EnergyMath.Result energy = EnergyMath.tick(stats, data.storedEnergy(), RipperdocConfig.BASE_ENERGY_CAPACITY.getAsInt());

        // Removing a battery can leave more energy than the body can now hold.
        data.setStoredEnergy(Math.min(data.storedEnergy(), energy.capacity()));
        data.setPowered(energy.powered());
        updateStatus(data, energy, stats);
        applyAttributes(player, data, entries);
        player.syncData(ModAttachments.CYBERWARE);
    }

    /** Runs once per second for every player. */
    public static void tickSecond(ServerPlayer player) {
        CyberwareData data = ensureInitialized(player);
        List<CyberwareData.Entry> entries = data.entries();
        List<ImplantStats> stats = statsOf(player, entries);
        EnergyMath.Result energy = EnergyMath.tick(stats, data.storedEnergy(), RipperdocConfig.BASE_ENERGY_CAPACITY.getAsInt());

        // What the producers made that had nowhere to go: a load-following source like the reactor doesn't pay for it.
        Implants.state(player).lastWastedEnergy = Math.max(0,
                Math.min(Math.max(data.storedEnergy(), 0), energy.capacity()) + energy.production() - energy.consumption() - energy.stored());
        boolean changed = energy.stored() != data.storedEnergy();
        data.setStoredEnergy(energy.stored());
        boolean[] before = data.powered();
        data.setPowered(energy.powered());
        changed |= updateStatus(data, energy, stats);

        boolean powerChanged = !Arrays.equals(before, energy.powered());
        if (powerChanged) {
            applyAttributes(player, data, entries);
            changed = true;
            if (deadLimbs(data, entries, energy.powered()) && !deadLimbs(data, entries, before)) {
                player.sendSystemMessage(Component.translatable("ripperdoc.limbs.unpowered").withStyle(ChatFormatting.GOLD));
            }
        }

        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).stack().getItem() instanceof ImplantItem implant) {
                ItemStack stack = entries.get(i).stack();
                implant.tickSecond(player, stack, energy.powered()[i] && ImplantItem.isEnabled(stack));
            }
        }

        if (countDownJams(entries)) {
            refresh(player);
            changed = false;
        }

        applyMissingEssentials(player, data);
        Psychosis.apply(player, data);
        if (Wear.isDue(player)) {
            Wear.wearDown(player);
            changed = false;
        }

        if (changed) {
            player.syncData(ModAttachments.CYBERWARE);
        }
    }

    /** True if a cyberarm or cyberleg is installed but gets no power. */
    private static boolean deadLimbs(CyberwareData data, List<CyberwareData.Entry> entries, boolean[] powered) {
        for (int i = 0; i < entries.size() && i < powered.length; i++) {
            if (!powered[i] && entries.get(i).stack().getItem() instanceof ImplantItem implant && !implant.isNatural()
                    && implant.essential() != null && implant.essential().isLimb()) {
                return true;
            }
        }
        return false;
    }

    /** Lets quickhacked implants count down a second. Returns true if one came back on. */
    private static boolean countDownJams(List<CyberwareData.Entry> entries) {
        boolean recovered = false;
        for (CyberwareData.Entry entry : entries) {
            ItemStack stack = entry.stack();
            Integer left = stack.get(ModDataComponents.JAMMED.get());
            if (left == null) continue;
            if (left <= 1) {
                stack.remove(ModDataComponents.JAMMED.get());
                recovered = true;
            } else {
                stack.set(ModDataComponents.JAMMED.get(), left - 1);
            }
        }
        return recovered;
    }

    /** Switches an installed implant on or off. Returns false if it can't be switched. */
    public static boolean toggle(ServerPlayer player, BodySlot slot, int index) {
        CyberwareData data = ensureInitialized(player);
        List<ItemStack> inSlot = data.get(slot);
        if (index < 0 || index >= inSlot.size()) return false;
        ItemStack stack = inSlot.get(index);
        if (!(stack.getItem() instanceof ImplantItem implant) || !implant.isToggleable() || Wear.isBroken(stack)) return false;
        ImplantItem.setEnabled(stack, !ImplantItem.isEnabled(stack));
        refresh(player);
        return true;
    }

    /** Spends stored energy outside the regular grid (for one-off effects). Returns false if there isn't enough. */
    public static boolean drawEnergy(ServerPlayer player, int amount) {
        CyberwareData data = data(player);
        if (data.storedEnergy() < amount) return false;
        data.setStoredEnergy(data.storedEnergy() - amount);
        player.syncData(ModAttachments.CYBERWARE);
        return true;
    }

    /** Adds energy from outside, like a charger. Returns how much fit. */
    public static int charge(ServerPlayer player, int amount) {
        CyberwareData data = ensureInitialized(player);
        int added = Math.max(0, Math.min(amount, data.energyCapacity() - data.storedEnergy()));
        if (added > 0) {
            data.setStoredEnergy(data.storedEnergy() + added);
            player.syncData(ModAttachments.CYBERWARE);
        }
        return added;
    }

    private static boolean updateStatus(CyberwareData data, EnergyMath.Result energy, List<ImplantStats> stats) {
        int maxHumanity = Humanity.max(RipperdocConfig.MAX_HUMANITY.getAsInt(), RipperdocConfig.HUMANITY_CAP.getAsInt(),
                data.bonusHumanity());
        int humanity = Humanity.compute(maxHumanity, stats);
        // Only implants bring it on: a body with none stays sane however low the server sets humanity.
        // A full borg has nothing human left to lose: no cyberpsychosis, whatever the humanity.
        int level = Psychosis.mode() != RipperdocConfig.PsychosisMode.OFF && !data.hasNoCyberware() && !data.isBorg()
                ? Humanity.psychosisLevel(humanity,
                        RipperdocConfig.LEVEL_1_BELOW.getAsInt(),
                        RipperdocConfig.LEVEL_2_BELOW.getAsInt(),
                        RipperdocConfig.LEVEL_3_BELOW.getAsInt())
                : 0;
        return data.updateStatus(energy.capacity(), energy.production(), energy.demand(), humanity, maxHumanity, level);
    }

    /** Humanity left with these implants. Both the body and the surgery preview count it here. */
    public static int humanity(CyberwareData body, int maxHumanity) {
        return Humanity.compute(maxHumanity, statsOf(body.entries(),
                (implant, stack, copy) -> new ImplantStats(implant.humanityCost(stack, copy), 0, 0, 0)));
    }

    private static List<ImplantStats> statsOf(Player player, List<CyberwareData.Entry> entries) {
        return statsOf(entries, (implant, stack, copy) -> implant.currentStats(player, stack, copy));
    }

    @FunctionalInterface
    private interface CopyStats {
        /** @param copy how many copies of this implant come before it, which can change what it costs */
        ImplantStats of(ImplantItem implant, ItemStack stack, int copy);
    }

    private static List<ImplantStats> statsOf(List<CyberwareData.Entry> entries, CopyStats stats) {
        List<ImplantStats> result = new ArrayList<>(entries.size());
        Map<Item, Integer> copies = new HashMap<>();
        for (CyberwareData.Entry entry : entries) {
            if (entry.stack().getItem() instanceof ImplantItem implant) {
                int copy = copies.merge(implant, 1, Integer::sum) - 1;
                result.add(stats.of(implant, entry.stack(), copy));
            } else {
                result.add(ImplantStats.NONE);
            }
        }
        return result;
    }

    // ---- Attributes ----

    private static final ResourceLocation LEFT_LEG_PENALTY = Ripperdoc.id("missing_left_leg");
    private static final ResourceLocation RIGHT_LEG_PENALTY = Ripperdoc.id("missing_right_leg");
    private static final ResourceLocation NO_LEGS_JUMP = Ripperdoc.id("missing_legs_jump");
    /** How much jump two cyberlegs without power lose: what's left still clears a block. */
    public static final double UNPOWERED_LEGS_JUMP_LOSS = 0.1;

    private static void applyAttributes(ServerPlayer player, CyberwareData data, List<CyberwareData.Entry> entries) {
        for (CyberwareData.AppliedModifier applied : data.appliedModifiers()) {
            AttributeInstance instance = player.getAttribute(applied.attribute());
            if (instance != null) instance.removeModifier(applied.id());
        }
        data.appliedModifiers().clear();

        boolean[] powered = data.powered();
        Set<Item> applied = new HashSet<>();
        for (int i = 0; i < entries.size() && i < powered.length; i++) {
            CyberwareData.Entry entry = entries.get(i);
            if (!powered[i] || !(entry.stack().getItem() instanceof ImplantItem implant) || isDisabled(implant)
                    || !ImplantItem.isEnabled(entry.stack())) continue;
            if (!applied.add(implant) && implant.attributesOnce()) continue;

            List<ImplantItem.AttributeBonus> bonuses = implant.attributes();
            for (int j = 0; j < bonuses.size(); j++) {
                ImplantItem.AttributeBonus bonus = bonuses.get(j);
                ResourceLocation id = Ripperdoc.id("implant/" + entry.slot().getSerializedName() + "/" + entry.index() + "/" + j);
                addTracked(player, data, bonus.attribute(), id, bonus.amount(), bonus.operation());
            }
        }

        // A missing (or unpowered) leg slows you down a lot. With no legs at all you can't jump; on two
        // dead cyberlegs you still clear one block, so you can always climb out of a hole.
        boolean left = data.hasWorkingEssential(Essential.LEFT_LEG);
        boolean right = data.hasWorkingEssential(Essential.RIGHT_LEG);
        if (!left) addTracked(player, data, Attributes.MOVEMENT_SPEED, LEFT_LEG_PENALTY, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (!right) addTracked(player, data, Attributes.MOVEMENT_SPEED, RIGHT_LEG_PENALTY, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (!left && !right) {
            boolean noLegs = data.findEssential(Essential.LEFT_LEG) == null && data.findEssential(Essential.RIGHT_LEG) == null;
            addTracked(player, data, Attributes.JUMP_STRENGTH, NO_LEGS_JUMP, noLegs ? -1.0 : -UNPOWERED_LEGS_JUMP_LOSS,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void addTracked(ServerPlayer player, CyberwareData data, Holder<Attribute> attribute, ResourceLocation id,
                                   double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        data.appliedModifiers().add(new CyberwareData.AppliedModifier(attribute, id));
    }

    /** Adds or removes a modifier that's switched on and off by an implant effect. */
    public static void setModifier(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id, double amount,
                                   AttributeModifier.Operation operation, boolean active) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        if (active) {
            AttributeModifier existing = instance.getModifier(id);
            if (existing == null || existing.amount() != amount) {
                instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
            }
        } else if (instance.hasModifier(id)) {
            instance.removeModifier(id);
        }
    }

    // ---- Missing body parts ----

    private static void applyMissingEssentials(ServerPlayer player, CyberwareData data) {
        if (isProtected(player)) return;

        if (data.findEssential(Essential.BRAIN) == null) {
            kill(player, ModDamageTypes.BRAINLESS);
            return;
        }
        if (data.findEssential(Essential.HEART) == null) {
            kill(player, ModDamageTypes.HEARTLESS);
            return;
        }
        if (data.findEssential(Essential.BONE) == null) {
            kill(player, ModDamageTypes.SPINELESS);
            return;
        }
        if (data.findEssential(Essential.MUSCLE) == null) {
            kill(player, ModDamageTypes.NO_MUSCLES);
            return;
        }

        boolean emergencyPower = onEmergencyPower(player);
        if (data.isBorg()) {
            // A full borg doesn't die of an empty battery: it shuts down and reboots.
            if (!emergencyPower && (!data.hasWorkingEssential(Essential.HEART) || !data.hasWorkingEssential(Essential.LUNGS)
                    || !data.hasWorkingEssential(Essential.MUSCLE))) {
                com.benjaamonti.ripperdoc.borg.FullBorg.shutDown(player);
            }
            return;
        }
        if (!data.hasWorkingEssential(Essential.HEART) && !emergencyPower) {
            // A cyberheart without power stops pumping, and that's the end of it.
            kill(player, ModDamageTypes.HEARTLESS);
            return;
        }
        if (!data.hasWorkingEssential(Essential.MUSCLE)) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 2, true, true));
        }
        if (!data.hasWorkingEssential(Essential.EYES)) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, true, false));
        }
        if (!data.hasWorkingEssential(Essential.LUNGS) && !emergencyPower && !player.canBreatheUnderwater()) {
            player.hurt(player.damageSources().drown(), 2.0f);
        }
    }

    /**
     * Gives a body that just came back a minute of emergency power: an unpowered heart or lungs
     * don't hurt it yet. Without it, a player who died with an empty battery and nothing to charge it
     * (a solarskin at night) would respawn and die again every second.
     */
    public static void startEmergencyPower(ServerPlayer player) {
        Implants.state(player).emergencyPowerUntil = player.level().getGameTime() + EMERGENCY_POWER_SECONDS * 20L;
        CyberwareData data = ensureInitialized(player);
        if (!data.hasWorkingEssential(Essential.HEART) || !data.hasWorkingEssential(Essential.LUNGS)) {
            player.sendSystemMessage(Component.translatable("ripperdoc.emergency_power", EMERGENCY_POWER_SECONDS)
                    .withStyle(ChatFormatting.RED));
        }
    }

    public static boolean onEmergencyPower(ServerPlayer player) {
        return player.level().getGameTime() < Implants.state(player).emergencyPowerUntil;
    }

    private static void kill(ServerPlayer player, ResourceKey<DamageType> type) {
        player.hurt(ModDamageTypes.source(player.level(), type), Float.MAX_VALUE);
    }

    /** How well a hand works, going by the arm behind it. */
    public enum Grip {
        /** A flesh arm, or a cyberarm with power. */
        FULL,
        /** A cyberarm without power: it still moves, but slowly and weakly, and its upgrades are off. */
        WEAK,
        /** No arm at all: the hand can't do anything. */
        NONE
    }

    /** The arm on the side of the given hand. */
    public static Essential arm(Player player, boolean mainHand) {
        boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
        return mainHand == rightHanded ? Essential.RIGHT_ARM : Essential.LEFT_ARM;
    }

    public static Grip grip(Player player, boolean mainHand) {
        CyberwareData data = data(player);
        if (!data.isInitialized()) return Grip.FULL;
        Essential arm = arm(player, mainHand);
        if (data.findEssential(arm) == null) return Grip.NONE;
        return data.hasWorkingEssential(arm) ? Grip.FULL : Grip.WEAK;
    }

    /**
     * Whether the given hand has an arm behind it. A cyberarm without power still counts: it never
     * leaves you unable to eat, open a door or get to a charger, only slower and weaker.
     */
    public static boolean canUseHand(Player player, boolean mainHand) {
        return grip(player, mainHand) != Grip.NONE;
    }

    // ---- Helpers ----

    /** Creative and spectator players don't suffer from missing parts or psychosis. */
    public static boolean isProtected(Player player) {
        // Checks the abilities rather than the game mode, so test players in survival rules are affected too.
        return player.getAbilities().invulnerable || player.isSpectator();
    }

    public static boolean isDisabled(ImplantItem implant) {
        String id = BuiltInRegistries.ITEM.getKey(implant).toString();
        return RipperdocConfig.DISABLED_IMPLANTS.get().contains(id);
    }

    private static boolean conflicts(ImplantItem implant, Item other) {
        ResourceLocation otherId = BuiltInRegistries.ITEM.getKey(other);
        if (implant.incompatible().contains(otherId)) return true;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(implant);
        return other instanceof ImplantItem otherImplant && otherImplant.incompatible().contains(id);
    }
}
