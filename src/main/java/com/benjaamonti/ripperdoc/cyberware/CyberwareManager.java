package com.benjaamonti.ripperdoc.cyberware;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Server-side rules for installing cyberware and keeping it running.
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
        INCOMPATIBLE;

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

    public static CyberwareData data(Player player) {
        return player.getData(ModAttachments.CYBERWARE);
    }

    // ---- Installing and removing ----

    public static InstallResult canInstall(Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof ImplantItem implant)) return InstallResult.NOT_AN_IMPLANT;
        if (isDisabled(implant)) return InstallResult.DISABLED;

        CyberwareData data = data(player);
        if (data.get(implant.slot()).size() >= BodySlot.CAPACITY) return InstallResult.SLOT_FULL;
        if (data.countInstalled(implant) >= implant.maxInstalled()) return InstallResult.LIMIT_REACHED;
        for (ResourceLocation required : implant.requires()) {
            if (data.countInstalled(BuiltInRegistries.ITEM.get(required)) == 0) return InstallResult.MISSING_REQUIREMENT;
        }
        for (CyberwareData.Entry entry : data.entries()) {
            if (conflicts(implant, entry.stack().getItem())) return InstallResult.INCOMPATIBLE;
        }
        return InstallResult.SUCCESS;
    }

    public static InstallResult install(ServerPlayer player, ItemStack stack) {
        InstallResult result = canInstall(player, stack);
        if (result == InstallResult.SUCCESS) {
            ImplantItem implant = (ImplantItem) stack.getItem();
            data(player).add(implant.slot(), stack);
            refresh(player);
        }
        return result;
    }

    public static Removal remove(ServerPlayer player, BodySlot slot, int index) {
        CyberwareData data = data(player);
        List<ItemStack> inSlot = data.get(slot);
        if (index < 0 || index >= inSlot.size()) return new Removal(RemoveResult.NOTHING_THERE, ItemStack.EMPTY);

        Item item = inSlot.get(index).getItem();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (data.countInstalled(item) == 1) {
            for (CyberwareData.Entry entry : data.entries()) {
                if (entry.stack().getItem() instanceof ImplantItem other && other.requires().contains(id)) {
                    return new Removal(RemoveResult.REQUIRED_BY_OTHER, ItemStack.EMPTY);
                }
            }
        }

        ItemStack removed = data.remove(slot, index);
        refresh(player);
        return new Removal(RemoveResult.SUCCESS, removed);
    }

    public static List<ItemStack> clear(ServerPlayer player) {
        CyberwareData data = data(player);
        List<ItemStack> removed = new ArrayList<>();
        for (CyberwareData.Entry entry : data.entries()) {
            removed.add(entry.stack());
        }
        data.clear();
        refresh(player);
        return removed;
    }

    // ---- Updating ----

    /**
     * Recomputes power, humanity and attribute bonuses right away, without spending energy.
     * Call after the installed implants change, or when the player entity is recreated.
     */
    public static void refresh(ServerPlayer player) {
        CyberwareData data = data(player);
        List<CyberwareData.Entry> entries = data.entries();
        List<ImplantStats> stats = statsOf(entries);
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
        CyberwareData data = data(player);
        if (data.isEmpty() && data.storedEnergy() == 0 && data.energyCapacity() == 0 && data.psychosisLevel() == 0) {
            return;
        }

        List<CyberwareData.Entry> entries = data.entries();
        List<ImplantStats> stats = statsOf(entries);
        EnergyMath.Result energy = EnergyMath.tick(stats, data.storedEnergy(), RipperdocConfig.BASE_ENERGY_CAPACITY.getAsInt());

        boolean changed = energy.stored() != data.storedEnergy();
        data.setStoredEnergy(energy.stored());
        boolean[] before = data.powered();
        data.setPowered(energy.powered());
        changed |= updateStatus(data, energy, stats);

        if (!Arrays.equals(before, energy.powered())) {
            applyAttributes(player, data, entries);
        }

        applyPsychosis(player, data.psychosisLevel());

        if (changed) {
            player.syncData(ModAttachments.CYBERWARE);
        }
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

    private static List<ImplantStats> statsOf(List<CyberwareData.Entry> entries) {
        List<ImplantStats> stats = new ArrayList<>(entries.size());
        for (CyberwareData.Entry entry : entries) {
            stats.add(entry.stack().getItem() instanceof ImplantItem implant ? implant.stats() : ImplantStats.NONE);
        }
        return stats;
    }

    // ---- Attributes ----

    private static void applyAttributes(ServerPlayer player, CyberwareData data, List<CyberwareData.Entry> entries) {
        for (CyberwareData.AppliedModifier applied : data.appliedModifiers()) {
            AttributeInstance instance = player.getAttribute(applied.attribute());
            if (instance != null) instance.removeModifier(applied.id());
        }
        data.appliedModifiers().clear();

        boolean[] powered = data.powered();
        for (int i = 0; i < entries.size() && i < powered.length; i++) {
            CyberwareData.Entry entry = entries.get(i);
            if (!powered[i] || !(entry.stack().getItem() instanceof ImplantItem implant) || isDisabled(implant)) continue;

            List<ImplantItem.AttributeBonus> bonuses = implant.attributes();
            for (int j = 0; j < bonuses.size(); j++) {
                ImplantItem.AttributeBonus bonus = bonuses.get(j);
                AttributeInstance instance = player.getAttribute(bonus.attribute());
                if (instance == null) continue;
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Ripperdoc.MOD_ID,
                        "implant/" + entry.slot().getSerializedName() + "/" + entry.index() + "/" + j);
                instance.addOrUpdateTransientModifier(new AttributeModifier(id, bonus.amount(), bonus.operation()));
                data.appliedModifiers().add(new CyberwareData.AppliedModifier(bonus.attribute(), id));
            }
        }

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    // ---- Cyberpsychosis ----

    private static void applyPsychosis(ServerPlayer player, int level) {
        if (level <= 0 || player.isCreative() || player.isSpectator()) return;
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
            if (random.nextFloat() < 0.05f) {
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, true, true));
            }
            int interval = RipperdocConfig.REJECTION_INTERVAL.getAsInt();
            if ((player.tickCount / 20) % interval == 0) {
                player.hurt(ModDamageTypes.rejection(player.level()), (float) RipperdocConfig.REJECTION_DAMAGE.getAsDouble());
            }
        }
    }

    private static void refreshEffect(ServerPlayer player, Holder<MobEffect> effect) {
        player.addEffect(new MobEffectInstance(effect, 60, 0, true, true));
    }

    // ---- Helpers ----

    private static boolean isDisabled(ImplantItem implant) {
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
