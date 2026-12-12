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

/**
 * Everything a player has installed, plus the state of their power grid and humanity.
 * <p>
 * Installed implants and stored energy are saved with the player. The rest is recomputed
 * on the server every second and only sent to clients for display.
 */
public final class CyberwareData {
    private final EnumMap<BodySlot, List<ItemStack>> installed = new EnumMap<>(BodySlot.class);
    private int storedEnergy;

    // Recomputed by the server, synced for the HUD.
    private int energyCapacity;
    private int energyProduction;
    private int energyDemand;
    private int humanity;
    private int maxHumanity;
    private int psychosisLevel;

    // Server only, never saved or synced.
    private boolean[] powered = new boolean[0];
    private final List<AppliedModifier> appliedModifiers = new ArrayList<>();

    public record AppliedModifier(Holder<Attribute> attribute, ResourceLocation id) {}

    public record Entry(BodySlot slot, int index, ItemStack stack) {}

    public CyberwareData() {}

    private CyberwareData(Map<BodySlot, List<ItemStack>> installed, int storedEnergy) {
        installed.forEach((slot, stacks) -> this.installed.put(slot, new ArrayList<>(stacks)));
        this.storedEnergy = storedEnergy;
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

    public boolean isEmpty() {
        return installed.isEmpty();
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
            Codec.INT.optionalFieldOf("energy", 0).forGetter(data -> data.storedEnergy)
    ).apply(instance, CyberwareData::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, Map<BodySlot, List<ItemStack>>> INSTALLED_STREAM_CODEC =
            ByteBufCodecs.map(HashMap::new, BodySlot.STREAM_CODEC, ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()));

    public static final StreamCodec<RegistryFriendlyByteBuf, CyberwareData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                INSTALLED_STREAM_CODEC.encode(buf, data.installed);
                buf.writeVarInt(data.storedEnergy);
                buf.writeVarInt(data.energyCapacity);
                buf.writeVarInt(data.energyProduction);
                buf.writeVarInt(data.energyDemand);
                buf.writeInt(data.humanity);
                buf.writeVarInt(data.maxHumanity);
                buf.writeVarInt(data.psychosisLevel);
            },
            buf -> {
                CyberwareData data = new CyberwareData(INSTALLED_STREAM_CODEC.decode(buf), buf.readVarInt());
                data.energyCapacity = buf.readVarInt();
                data.energyProduction = buf.readVarInt();
                data.energyDemand = buf.readVarInt();
                data.humanity = buf.readInt();
                data.maxHumanity = buf.readVarInt();
                data.psychosisLevel = buf.readVarInt();
                return data;
            });
}
