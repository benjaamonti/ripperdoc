package com.benjaamonti.ripperdoc.registry;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.implant.ImplantState;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Ripperdoc.MOD_ID);

    private static final ResourceLocation SYNC_CHANNEL = ResourceLocation.fromNamespaceAndPath("neoforge", "sync_attachments");

    /** Installed cyberware. Kept on death and synced to clients. */
    public static final Supplier<AttachmentType<CyberwareData>> CYBERWARE = ATTACHMENTS.register("cyberware",
            () -> AttachmentType.builder(CyberwareData::new)
                    .serialize(CyberwareData.CODEC)
                    .copyOnDeath()
                    // Only send to connections that can receive it (fake players and test players can't).
                    .sync((holder, to) -> to.connection != null && to.connection.hasChannel(SYNC_CHANNEL),
                            CyberwareData.STREAM_CODEC)
                    .build());

    /** Timers and counters for implant effects. Never saved or synced. */
    public static final Supplier<AttachmentType<ImplantState>> IMPLANT_STATE = ATTACHMENTS.register("implant_state",
            () -> AttachmentType.builder(ImplantState::new).build());

    /** The monowire line a player is holding. Never saved or synced (the line is an entity of its own). */
    public static final Supplier<AttachmentType<com.benjaamonti.ripperdoc.grapple.Grapple.State>> GRAPPLE = ATTACHMENTS.register("grapple",
            () -> AttachmentType.builder(com.benjaamonti.ripperdoc.grapple.Grapple.State::new).build());

    /** Implants put in a pet. Saved with the pet and synced so the plating shows on it. */
    public static final Supplier<AttachmentType<com.benjaamonti.ripperdoc.pet.PetCyberware>> PET_CYBERWARE = ATTACHMENTS.register("pet_cyberware",
            () -> AttachmentType.builder(() -> com.benjaamonti.ripperdoc.pet.PetCyberware.NONE)
                    .serialize(com.benjaamonti.ripperdoc.pet.PetCyberware.CODEC)
                    .sync((holder, to) -> to.connection != null && to.connection.hasChannel(SYNC_CHANNEL),
                            com.benjaamonti.ripperdoc.pet.PetCyberware.STREAM_CODEC)
                    .build());

    /** Progress towards going full borg, and shutdowns once there. Saved, kept on death and synced. */
    public static final Supplier<AttachmentType<com.benjaamonti.ripperdoc.borg.BorgState>> BORG = ATTACHMENTS.register("borg",
            () -> AttachmentType.builder(com.benjaamonti.ripperdoc.borg.BorgState::new)
                    .serialize(com.benjaamonti.ripperdoc.borg.BorgState.CODEC)
                    .copyOnDeath()
                    .sync((holder, to) -> to.connection != null && to.connection.hasChannel(SYNC_CHANNEL),
                            com.benjaamonti.ripperdoc.borg.BorgState.STREAM_CODEC)
                    .build());

    private ModAttachments() {}
}
