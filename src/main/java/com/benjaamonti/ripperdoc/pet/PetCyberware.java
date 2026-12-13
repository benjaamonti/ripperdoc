package com.benjaamonti.ripperdoc.pet;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** The implants in one pet, in the order they went in. */
public record PetCyberware(List<PetImplant> implants) {
    public static final PetCyberware NONE = new PetCyberware(List.of());
    public static final Codec<PetCyberware> CODEC = PetImplant.CODEC.listOf().xmap(PetCyberware::new, PetCyberware::implants);
    public static final StreamCodec<ByteBuf, PetCyberware> STREAM_CODEC =
            PetImplant.STREAM_CODEC.apply(ByteBufCodecs.list(PetImplant.values().length)).map(PetCyberware::new, PetCyberware::implants);

    public PetCyberware {
        implants = List.copyOf(implants);
    }

    public boolean has(PetImplant implant) {
        return implants.contains(implant);
    }

    public boolean isEmpty() {
        return implants.isEmpty();
    }

    public PetCyberware with(PetImplant implant) {
        List<PetImplant> list = new ArrayList<>(implants);
        list.add(implant);
        return new PetCyberware(list);
    }

    public PetCyberware withoutLast() {
        return implants.isEmpty() ? this : new PetCyberware(implants.subList(0, implants.size() - 1));
    }
}
