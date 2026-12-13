package com.benjaamonti.ripperdoc.cyberware;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Everything a player has installed, plus the state of their power grid and humanity.
 * <p>
 * Installed implants, stored energy, humanity gained from engrams, cyberpsychosis breakdown time
 * and whether the body was set up are saved with the player.
 * The rest is recomputed on the server every second and only sent to clients.
 */
public final class CyberwareData {
    private final EnumMap<BodySlot, List<ItemStack>> installed = new EnumMap<>(BodySlot.class);
    private int storedEnergy;
    private boolean initialized;
    private int bonusHumanity;
    private int breakdownSeconds;
    /** Fully converted to a machine: no humanity limit, more room in every slot. */
    private boolean borg;

    // Recomputed by the server, synced to clients.
    private int energyCapacity;
    private int energyProduction;
    private int energyDemand;
    private int humanity;
    private int maxHumanity;
    private int psychosisLevel;
    private boolean[] powered = new boolean[0];

    // Server only, never saved or synced.
    private final List<AppliedModifier> appliedModifiers = new ArrayList<>();

    public record AppliedModifier(Holder<Attribute> attribute, ResourceLocation id) {}

    public record Entry(BodySlot slot, int index, ItemStack stack) {}

    public CyberwareData() {}

    private CyberwareData(Map<BodySlot, List<ItemStack>> installed, int storedEnergy, boolean initialized) {
        installed.forEach((slot, stacks) -> this.installed.put(slot, new ArrayList<>(stacks)));
        this.storedEnergy = storedEnergy;
        this.initialized = initialized;
    }

    private CyberwareData(Map<BodySlot, List<ItemStack>> installed, int storedEnergy, boolean initialized,
            int bonusHumanity, int breakdownSeconds, boolean borg) {
        this(installed, storedEnergy, initialized);
        this.bonusHumanity = bonusHumanity;
        this.breakdownSeconds = breakdownSeconds;
        this.borg = borg;
    }

    // ---- Installed implants ----

    public List<ItemStack> get(BodySlot slot) {
        List<ItemStack> list = installed.get(slot);
        return list == null ? List.of() : Collections.unmodifiableList(list);
    }

    public void add(BodySlot slot, ItemStack stack) {
        installed.computeIfAbsent(slot, s -> new ArrayList<>()).add(stack.copyWithCount(1));
    }

    public ItemStack remove(BodySlot slot, int index) {
        List<ItemStack> list = installed.get(slot);
        if (list == null || index < 0 || index >= list.size()) return ItemStack.EMPTY;
        ItemStack removed = list.remove(index);
        if (list.isEmpty()) installed.remove(slot);
        return removed;
    }

    public void clear() {
        installed.clear();
    }

    /** A copy of the installed implants, for planning changes without touching the real body. */
    public CyberwareData copy() {
        CyberwareData copy = new CyberwareData(Map.of(), storedEnergy, initialized);
        installed.forEach((slot, stacks) -> {
            List<ItemStack> list = new ArrayList<>(stacks.size());
            for (ItemStack stack : stacks) list.add(stack.copy());
            copy.installed.put(slot, list);
        });
        copy.maxHumanity = maxHumanity;
        copy.bonusHumanity = bonusHumanity;
        copy.borg = borg;
        return copy;
    }

    /** Replaces the installed implants with the ones in {@code other}. */
    public void setInstalledFrom(CyberwareData other) {
        installed.clear();
        other.installed.forEach((slot, stacks) -> {
            List<ItemStack> list = new ArrayList<>(stacks.size());
            for (ItemStack stack : stacks) list.add(stack.copy());
            installed.put(slot, list);
        });
    }

    /** True if nothing but natural body parts is installed. */
    public boolean hasNoCyberware() {
        for (List<ItemStack> list : installed.values()) {
            for (ItemStack stack : list) {
                if (!(stack.getItem() instanceof ImplantItem implant) || !implant.isNatural()) return false;
            }
        }
        return true;
    }

    /** All installed implants, ordered by body slot and then install order. */
    public List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (BodySlot slot : BodySlot.values()) {
            List<ItemStack> list = installed.get(slot);
            if (list == null) continue;
            for (int i = 0; i < list.size(); i++) {
                entries.add(new Entry(slot, i, list.get(i)));
            }
        }
        return entries;
    }

    public int countInstalled(Item item) {
        int count = 0;
        for (List<ItemStack> list : installed.values()) {
            for (ItemStack stack : list) {
                if (stack.is(item)) count++;
            }
        }
        return count;
    }

    /** How many copies of the item are installed and currently powered. */
    public int countActive(Item item) {
        int count = 0;
        int i = 0;
        for (BodySlot slot : BodySlot.values()) {
            List<ItemStack> list = installed.get(slot);
            if (list == null) continue;
            for (ItemStack stack : list) {
                if (stack.is(item) && ImplantItem.isEnabled(stack) && (i >= powered.length || powered[i])) count++;
                i++;
            }
        }
        return count;
    }

    public boolean isActive(Item item) {
        return countActive(item) > 0;
    }

    /** True if this installed stack is powered and switched on. */
    public boolean isActive(ItemStack installed) {
        List<Entry> entries = entries();
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).stack() == installed) {
                return ImplantItem.isEnabled(installed) && (i >= powered.length || powered[i]);
            }
        }
        return false;
    }

    /** The first installed stack of the item, to read or update its state. */
    public ItemStack findInstalled(Item item) {
        for (List<ItemStack> list : installed.values()) {
            for (ItemStack stack : list) {
                if (stack.is(item)) return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** The installed item filling the given essential role, if any. */
    @Nullable
    public Entry findEssential(Essential essential) {
        for (Entry entry : entries()) {
            if (entry.stack().getItem() instanceof ImplantItem implant && implant.essential() == essential) return entry;
        }
        return null;
    }

    /** True if the essential part is there and, if it's cyberware, powered. */
    public boolean hasWorkingEssential(Essential essential) {
        List<Entry> entries = entries();
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).stack().getItem() instanceof ImplantItem implant && implant.essential() == essential) {
                return implant.isNatural() || i >= powered.length || powered[i];
            }
        }
        return false;
    }

    public boolean isInitialized() {
        return initialized;
    }

    void setInitialized() {
        this.initialized = true;
    }

    // ---- Energy and humanity ----

    public int storedEnergy() {
        return storedEnergy;
    }

    public void setStoredEnergy(int storedEnergy) {
        this.storedEnergy = Math.max(0, storedEnergy);
    }

    public int energyCapacity() {
        return energyCapacity;
    }

    public int energyProduction() {
        return energyProduction;
    }

    public int energyDemand() {
        return energyDemand;
    }

    public int humanity() {
        return humanity;
    }

    public int maxHumanity() {
        return maxHumanity;
    }

    public int psychosisLevel() {
        return psychosisLevel;
    }

    /** Maximum humanity gained for good from memory engrams. Server only. */
    public int bonusHumanity() {
        return bonusHumanity;
    }

    public void setBonusHumanity(int bonusHumanity) {
        this.bonusHumanity = Math.max(0, bonusHumanity);
    }

    /** Seconds spent at the last stage of cyberpsychosis, towards a breakdown. Server only. */
    public int breakdownSeconds() {
        return breakdownSeconds;
    }

    public void setBreakdownSeconds(int breakdownSeconds) {
        this.breakdownSeconds = Math.max(0, breakdownSeconds);
    }

    /** True once the body has been fully converted to a machine. It never goes back. */
    public boolean isBorg() {
        return borg;
    }

    public void setBorg(boolean borg) {
        this.borg = borg;
    }

    /** How many implants each body slot takes: more once the body is all machine. */
    public int slotCapacity() {
        return borg ? com.benjaamonti.ripperdoc.borg.FullBorg.slotCapacity() : BodySlot.CAPACITY;
    }

    /** Stores freshly computed values. Returns true if anything a client can see changed. */
    boolean updateStatus(int capacity, int production, int demand, int humanity, int maxHumanity, int psychosisLevel) {
        boolean changed = capacity != this.energyCapacity || production != this.energyProduction
                || demand != this.energyDemand || humanity != this.humanity
                || maxHumanity != this.maxHumanity || psychosisLevel != this.psychosisLevel;
        this.energyCapacity = capacity;
        this.energyProduction = production;
        this.energyDemand = demand;
        this.humanity = humanity;
        this.maxHumanity = maxHumanity;
        this.psychosisLevel = psychosisLevel;
        return changed;
    }

    /** Power state for each entry in {@link #entries()} order. */
    public boolean[] powered() {
        return powered;
    }

    void setPowered(boolean[] powered) {
        this.powered = powered;
    }

    List<AppliedModifier> appliedModifiers() {
        return appliedModifiers;
    }

    // ---- Serialization ----

    private static final Codec<Map<BodySlot, List<ItemStack>>> INSTALLED_CODEC =
            Codec.unboundedMap(BodySlot.CODEC, ItemStack.CODEC.listOf());

    public static final Codec<CyberwareData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            INSTALLED_CODEC.optionalFieldOf("installed", Map.of()).forGetter(data -> data.installed),
            Codec.INT.optionalFieldOf("energy", 0).forGetter(data -> data.storedEnergy),
            Codec.BOOL.optionalFieldOf("initialized", false).forGetter(data -> data.initialized),
            Codec.INT.optionalFieldOf("bonus_humanity", 0).forGetter(data -> data.bonusHumanity),
            Codec.INT.optionalFieldOf("breakdown", 0).forGetter(data -> data.breakdownSeconds),
            Codec.BOOL.optionalFieldOf("borg", false).forGetter(data -> data.borg)
    ).apply(instance, CyberwareData::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, Map<BodySlot, List<ItemStack>>> INSTALLED_STREAM_CODEC =
            ByteBufCodecs.map(HashMap::new, BodySlot.STREAM_CODEC, ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()));

    public static final StreamCodec<RegistryFriendlyByteBuf, CyberwareData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                INSTALLED_STREAM_CODEC.encode(buf, data.installed);
                buf.writeVarInt(data.storedEnergy);
                buf.writeBoolean(data.initialized);
                buf.writeBoolean(data.borg);
                buf.writeVarInt(data.energyCapacity);
                buf.writeVarInt(data.energyProduction);
                buf.writeVarInt(data.energyDemand);
                buf.writeInt(data.humanity);
                buf.writeVarInt(data.maxHumanity);
                buf.writeVarInt(data.psychosisLevel);
                buf.writeVarInt(data.powered.length);
                for (boolean p : data.powered) buf.writeBoolean(p);
            },
            buf -> {
                CyberwareData data = new CyberwareData(INSTALLED_STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readBoolean());
                data.borg = buf.readBoolean();
                data.energyCapacity = buf.readVarInt();
                data.energyProduction = buf.readVarInt();
                data.energyDemand = buf.readVarInt();
                data.humanity = buf.readInt();
                data.maxHumanity = buf.readVarInt();
                data.psychosisLevel = buf.readVarInt();
                boolean[] powered = new boolean[buf.readVarInt()];
                for (int i = 0; i < powered.length; i++) powered[i] = buf.readBoolean();
                data.powered = powered;
                return data;
            });
}
