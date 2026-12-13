package com.benjaamonti.ripperdoc.cyberware;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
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
import org.jetbrains.annotations.Nullable;

/**
 * Server-side rules for installing cyberware and keeping the body running.
 */
public final class CyberwareManager {
    private CyberwareManager() {}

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

    public static InstallResult canInstall(Player player, ItemStack stack) {
        return canInstall(ensureInitialized(player), stack, false);
    }

    /**
     * @param replaceEssential if true, an essential part already filling the same role doesn't block the install
     */
    public static InstallResult canInstall(CyberwareData data, ItemStack stack, boolean replaceEssential) {
        if (!(stack.getItem() instanceof ImplantItem implant)) return InstallResult.NOT_AN_IMPLANT;
        if (isDisabled(implant)) return InstallResult.DISABLED;

        CyberwareData.Entry occupant = implant.essential() == null ? null : data.findEssential(implant.essential());
        if (occupant != null && !replaceEssential) return InstallResult.ESSENTIAL_OCCUPIED;

        int inSlot = data.get(implant.slot()).size() - (occupant != null && occupant.slot() == implant.slot() ? 1 : 0);
        if (inSlot >= BodySlot.CAPACITY) return InstallResult.SLOT_FULL;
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

        boolean changed = energy.stored() != data.storedEnergy();
        data.setStoredEnergy(energy.stored());
        boolean[] before = data.powered();
        data.setPowered(energy.powered());
        changed |= updateStatus(data, energy, stats);

        boolean powerChanged = !Arrays.equals(before, energy.powered());
        if (powerChanged) {
            applyAttributes(player, data, entries);
            changed = true;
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
        applyPsychosis(player, data.psychosisLevel());
        if (Wear.isDue(player)) {
            Wear.wearDown(player);
            changed = false;
        }

        if (changed) {
            player.syncData(ModAttachments.CYBERWARE);
        }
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
        int maxHumanity = RipperdocConfig.MAX_HUMANITY.getAsInt();
        int humanity = Humanity.compute(maxHumanity, stats);
        int level = RipperdocConfig.CYBERPSYCHOSIS_ENABLED.getAsBoolean()
                ? Humanity.psychosisLevel(humanity,
                        RipperdocConfig.LEVEL_1_BELOW.getAsInt(),
                        RipperdocConfig.LEVEL_2_BELOW.getAsInt(),
                        RipperdocConfig.LEVEL_3_BELOW.getAsInt())
                : 0;
        return data.updateStatus(energy.capacity(), energy.production(), energy.demand(), humanity, maxHumanity, level);
    }

    private static List<ImplantStats> statsOf(Player player, List<CyberwareData.Entry> entries) {
        List<ImplantStats> stats = new ArrayList<>(entries.size());
        Map<Item, Integer> copies = new HashMap<>();
        for (CyberwareData.Entry entry : entries) {
            if (entry.stack().getItem() instanceof ImplantItem implant) {
                int copy = copies.merge(implant, 1, Integer::sum) - 1;
                stats.add(implant.currentStats(player, entry.stack(), copy));
            } else {
                stats.add(ImplantStats.NONE);
            }
        }
        return stats;
    }

    // ---- Attributes ----

    private static final ResourceLocation LEFT_LEG_PENALTY = Ripperdoc.id("missing_left_leg");
    private static final ResourceLocation RIGHT_LEG_PENALTY = Ripperdoc.id("missing_right_leg");
    private static final ResourceLocation NO_LEGS_JUMP = Ripperdoc.id("missing_legs_jump");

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

        // A missing (or unpowered) leg slows you down a lot; with none at all you can't walk or jump.
        boolean left = data.hasWorkingEssential(Essential.LEFT_LEG);
        boolean right = data.hasWorkingEssential(Essential.RIGHT_LEG);
        if (!left) addTracked(player, data, Attributes.MOVEMENT_SPEED, LEFT_LEG_PENALTY, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (!right) addTracked(player, data, Attributes.MOVEMENT_SPEED, RIGHT_LEG_PENALTY, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (!left && !right) addTracked(player, data, Attributes.JUMP_STRENGTH, NO_LEGS_JUMP, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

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

        if (!data.hasWorkingEssential(Essential.HEART)) {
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
        if (!data.hasWorkingEssential(Essential.LUNGS) && !player.canBreatheUnderwater()) {
            player.hurt(player.damageSources().drown(), 2.0f);
        }
    }

    private static void kill(ServerPlayer player, ResourceKey<DamageType> type) {
        player.hurt(ModDamageTypes.source(player.level(), type), Float.MAX_VALUE);
    }

    /** Whether the given hand has a working arm behind it. */
    public static boolean canUseHand(Player player, boolean mainHand) {
        CyberwareData data = data(player);
        if (!data.isInitialized()) return true;
        boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
        Essential arm = mainHand == rightHanded ? Essential.RIGHT_ARM : Essential.LEFT_ARM;
        return data.hasWorkingEssential(arm);
    }

    // ---- Cyberpsychosis ----

    private static void applyPsychosis(ServerPlayer player, int level) {
        if (level <= 0 || isProtected(player)) return;
        if (player.hasEffect(ModEffects.NEUROPOZYNE)) return;
        RandomSource random = player.getRandom();

        float nauseaChance = switch (level) {
            case 1 -> 0.03f;
            case 2 -> 0.06f;
            default -> 0.10f;
        };
        if (random.nextFloat() < nauseaChance && !player.hasEffect(MobEffects.CONFUSION)) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0, true, true));
        }

        if (level >= 2) {
            refreshEffect(player, MobEffects.WEAKNESS);
            refreshEffect(player, MobEffects.HUNGER);
        }

        if (level >= 3) {
            refreshEffect(player, MobEffects.MOVEMENT_SLOWDOWN);
            refreshEffect(player, ModEffects.REJECTION);
            if (random.nextFloat() < 0.05f) {
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, true, true));
            }
            int interval = RipperdocConfig.REJECTION_INTERVAL.getAsInt();
            if ((player.tickCount / 20) % interval == 0) {
                player.hurt(ModDamageTypes.source(player.level(), ModDamageTypes.REJECTION),
                        (float) RipperdocConfig.REJECTION_DAMAGE.getAsDouble());
            }
        }
    }

    private static void refreshEffect(ServerPlayer player, Holder<MobEffect> effect) {
        player.addEffect(new MobEffectInstance(effect, 60, 0, true, true));
    }

    // ---- Helpers ----

    /** Creative and spectator players don't suffer from missing parts or psychosis. */
    public static boolean isProtected(Player player) {
        // Checks the abilities rather than the game mode, so test players in survival rules are affected too.
        return player.getAbilities().invulnerable || player.isSpectator();
    }

    /** Number of powered copies of an implant the entity has. Works on both sides. */
    public static int active(@Nullable Player player, Item item) {
        return player == null ? 0 : data(player).countActive(item);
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
