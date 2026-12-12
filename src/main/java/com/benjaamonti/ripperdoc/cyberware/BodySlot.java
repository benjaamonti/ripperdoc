package com.benjaamonti.ripperdoc.cyberware;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Places in the body where cyberware can be installed.
 */
public enum BodySlot implements StringRepresentable {
    EYES("eyes"),
    BRAIN("brain"),
    HEART("heart"),
    LUNGS("lungs"),
    ORGANS("organs"),
    SKIN("skin"),
    MUSCLE("muscle"),
    BONE("bone"),
    LEFT_ARM("left_arm"),
    RIGHT_ARM("right_arm"),
    LEFT_HAND("left_hand"),
    RIGHT_HAND("right_hand"),
    LEFT_LEG("left_leg"),
    RIGHT_LEG("right_leg"),
    LEFT_FOOT("left_foot"),
    RIGHT_FOOT("right_foot");

    /** How many implants fit in one body slot. */
    public static final int CAPACITY = 8;

    public static final Codec<BodySlot> CODEC = StringRepresentable.fromEnum(BodySlot::values);
    public static final StreamCodec<ByteBuf, BodySlot> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[i], BodySlot::ordinal);

    private final String name;

    BodySlot(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Component displayName() {
        return Component.translatable("ripperdoc.slot." + name);
    }

    public static BodySlot byName(String name) {
        for (BodySlot slot : values()) {
            if (slot.name.equals(name)) return slot;
        }
        return null;
    }
}
