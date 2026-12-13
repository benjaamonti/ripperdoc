package com.benjaamonti.ripperdoc.pet;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** The implants a ripperdoc can put in a pet. A pet holds at most one of each. */
public enum PetImplant implements StringRepresentable {
    /** Plates under the fur: more armor and toughness. */
    ARMOR_PLATING("armor_plating"),
    /** A titanium jaw: harder bites. Only fits pets that bite. */
    TITANIUM_JAW("titanium_jaw"),
    /** Servos in the legs: faster on its feet. */
    LEG_SERVOS("leg_servos"),
    /** Nanites that slowly heal wounds. */
    NANITE_REGENERATOR("nanite_regenerator");

    public static final Codec<PetImplant> CODEC = StringRepresentable.fromEnum(PetImplant::values);
    public static final StreamCodec<ByteBuf, PetImplant> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(i -> values()[Math.floorMod(i, values().length)], PetImplant::ordinal);

    private final String name;

    PetImplant(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The item's id path, e.g. pet_armor_plating. */
    public String itemName() {
        return "pet_" + name;
    }
}
