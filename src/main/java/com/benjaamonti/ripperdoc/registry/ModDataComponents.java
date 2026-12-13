package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Ripperdoc.MOD_ID);

    /** Salvaged from a cyberzombie: works, but costs half again as much humanity. */
    public static final Supplier<DataComponentType<Boolean>> SCAVENGED = COMPONENTS.registerComponentType("scavenged",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** Pulled off a cyberpsycho: costs a third less humanity and wears half as fast. */
    public static final Supplier<DataComponentType<Boolean>> MILITARY_GRADE = COMPONENTS.registerComponentType("military_grade",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** False when the player switched a toggleable implant off. Missing means on. */
    public static final Supplier<DataComponentType<Boolean>> ENABLED = COMPONENTS.registerComponentType("enabled",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** How worn out an implant is, from 0 to {@link com.benjaamonti.ripperdoc.cyberware.Wear#MAX}. Missing means new. */
    public static final Supplier<DataComponentType<Integer>> WEAR = COMPONENTS.registerComponentType("wear",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Coated in iridium at the iridium forge: the implant no longer wears. */
    /** Put in by a ripperdoc rather than a Surgery Chamber, so it costs more humanity. */
    public static final Supplier<DataComponentType<Boolean>> STREET_INSTALLED = COMPONENTS.registerComponentType("street_installed",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    public static final Supplier<DataComponentType<Boolean>> IRIDIUM_COATED = COMPONENTS.registerComponentType("iridium_coated",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** Air stored in a compressed oxygen implant, in ticks. */
    public static final Supplier<DataComponentType<Integer>> STORED_AIR = COMPONENTS.registerComponentType("stored_air",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Seconds of running left in an internal reactor's fuel cells. Missing means one full cell. */
    public static final Supplier<DataComponentType<Integer>> REACTOR_FUEL = COMPONENTS.registerComponentType("reactor_fuel",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Game time until which each of an installed implant's abilities is recharging, by ability. */
    public static final Supplier<DataComponentType<Map<String, Long>>> COOLDOWNS = COMPONENTS.registerComponentType("cooldowns",
            b -> b.persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG).xmap(Map::copyOf, map -> map))
                    .networkSynchronized(ByteBufCodecs.<io.netty.buffer.ByteBuf, String, Long, Map<String, Long>>map(
                                    HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_LONG)
                            .map(Map::copyOf, HashMap::new)));

    /** Experience points held by an experience capsule. */
    public static final Supplier<DataComponentType<Integer>> STORED_XP = COMPONENTS.registerComponentType("stored_xp",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** The item a blueprint teaches how to build. */
    public static final Supplier<DataComponentType<Item>> BLUEPRINT_OF = COMPONENTS.registerComponentType("blueprint_of",
            b -> b.persistent(BuiltInRegistries.ITEM.byNameCodec())
                    .networkSynchronized(ByteBufCodecs.registry(Registries.ITEM)));

    /** The ammunition loaded in an arm cannon. */
    public static final Supplier<DataComponentType<ItemContainerContents>> ARM_CANNON_MAGAZINE = COMPONENTS.registerComponentType(
            "arm_cannon_magazine", b -> b.persistent(ItemContainerContents.CODEC).networkSynchronized(ItemContainerContents.STREAM_CODEC));

    /** Which magazine slot an arm cannon fires from. */
    public static final Supplier<DataComponentType<Integer>> ARM_CANNON_SELECTED = COMPONENTS.registerComponentType(
            "arm_cannon_selected", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** RAM left in a cyberdeck. Missing means full. */
    public static final Supplier<DataComponentType<Integer>> RAM = COMPONENTS.registerComponentType(
            "ram", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Seconds an installed implant stays shut down by a quickhack. Missing means it works. */
    public static final Supplier<DataComponentType<Integer>> JAMMED = COMPONENTS.registerComponentType(
            "jammed", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    private ModDataComponents() {}
}
