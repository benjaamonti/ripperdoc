package com.benjaamonti.ripperdoc.network;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cannon.ArmCannon;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.grapple.Grapple;
import com.benjaamonti.ripperdoc.implant.LimbEffects;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The few messages the client and server trade outside of synced data. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    private ModNetwork() {}

    /** Asks the server to switch one installed implant on or off. */
    public record ToggleImplant(int slot, int index) implements CustomPacketPayload {
        public static final Type<ToggleImplant> TYPE = new Type<>(Ripperdoc.id("toggle_implant"));
        public static final StreamCodec<ByteBuf, ToggleImplant> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, ToggleImplant::slot, ByteBufCodecs.VAR_INT, ToggleImplant::index, ToggleImplant::new);

        @Override
        public Type<ToggleImplant> type() {
            return TYPE;
        }
    }

    /** Asks the server for the fine manipulators' crafting grid. */
    public record OpenCrafting() implements CustomPacketPayload {
        public static final OpenCrafting INSTANCE = new OpenCrafting();
        public static final Type<OpenCrafting> TYPE = new Type<>(Ripperdoc.id("open_crafting"));
        public static final StreamCodec<ByteBuf, OpenCrafting> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<OpenCrafting> type() {
            return TYPE;
        }
    }

    /** Tells a player their threat matrix dodged a hit, for the HUD. */
    public record Dodged() implements CustomPacketPayload {
        public static final Dodged INSTANCE = new Dodged();
        public static final Type<Dodged> TYPE = new Type<>(Ripperdoc.id("dodged"));
        public static final StreamCodec<ByteBuf, Dodged> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<Dodged> type() {
            return TYPE;
        }
    }

    /** Fires the monowire, or pulls it back in. */
    public record MonowireFire() implements CustomPacketPayload {
        public static final MonowireFire INSTANCE = new MonowireFire();
        public static final Type<MonowireFire> TYPE = new Type<>(Ripperdoc.id("monowire_fire"));
        public static final StreamCodec<ByteBuf, MonowireFire> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<MonowireFire> type() {
            return TYPE;
        }
    }

    /** Lets go of the anchored monowire. */
    public record MonowireRelease() implements CustomPacketPayload {
        public static final MonowireRelease INSTANCE = new MonowireRelease();
        public static final Type<MonowireRelease> TYPE = new Type<>(Ripperdoc.id("monowire_release"));
        public static final StreamCodec<ByteBuf, MonowireRelease> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<MonowireRelease> type() {
            return TYPE;
        }
    }

    /** Reels the monowire in (up) or out by one step. */
    public record MonowireClimb(boolean up, boolean playSound) implements CustomPacketPayload {
        public static final Type<MonowireClimb> TYPE = new Type<>(Ripperdoc.id("monowire_climb"));
        public static final StreamCodec<ByteBuf, MonowireClimb> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, MonowireClimb::up, ByteBufCodecs.BOOL, MonowireClimb::playSound, MonowireClimb::new);

        @Override
        public Type<MonowireClimb> type() {
            return TYPE;
        }
    }

    /** Right-click with an empty hand: fire the arm cannon. */
    public record ArmCannonFire() implements CustomPacketPayload {
        public static final ArmCannonFire INSTANCE = new ArmCannonFire();
        public static final Type<ArmCannonFire> TYPE = new Type<>(Ripperdoc.id("arm_cannon_fire"));
        public static final StreamCodec<ByteBuf, ArmCannonFire> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<ArmCannonFire> type() {
            return TYPE;
        }
    }

    /** Right-click with an empty hand: fire the arc cannon. */
    public record ArcCannonFire() implements CustomPacketPayload {
        public static final ArcCannonFire INSTANCE = new ArcCannonFire();
        public static final Type<ArcCannonFire> TYPE = new Type<>(Ripperdoc.id("arc_cannon_fire"));
        public static final StreamCodec<ByteBuf, ArcCannonFire> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<ArcCannonFire> type() {
            return TYPE;
        }
    }

    /** Select the next loaded magazine slot. */
    public record ArmCannonCycle() implements CustomPacketPayload {
        public static final ArmCannonCycle INSTANCE = new ArmCannonCycle();
        public static final Type<ArmCannonCycle> TYPE = new Type<>(Ripperdoc.id("arm_cannon_cycle"));
        public static final StreamCodec<ByteBuf, ArmCannonCycle> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<ArmCannonCycle> type() {
            return TYPE;
        }
    }

    /** Open the arm cannon's magazine. */
    public record ArmCannonMagazine() implements CustomPacketPayload {
        public static final ArmCannonMagazine INSTANCE = new ArmCannonMagazine();
        public static final Type<ArmCannonMagazine> TYPE = new Type<>(Ripperdoc.id("arm_cannon_magazine"));
        public static final StreamCodec<ByteBuf, ArmCannonMagazine> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<ArmCannonMagazine> type() {
            return TYPE;
        }
    }

    /** Asks the server to switch the Sandevistan on or off. */
    public record SandevistanToggle() implements CustomPacketPayload {
        public static final SandevistanToggle INSTANCE = new SandevistanToggle();
        public static final Type<SandevistanToggle> TYPE = new Type<>(Ripperdoc.id("sandevistan_toggle"));
        public static final StreamCodec<ByteBuf, SandevistanToggle> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<SandevistanToggle> type() {
            return TYPE;
        }
    }

    /** Tells clients that a player's Sandevistan field started or ended. */
    public record SandevistanField(int owner, boolean active, float radius, int slowdown, int ticksLeft) implements CustomPacketPayload {
        public static final Type<SandevistanField> TYPE = new Type<>(Ripperdoc.id("sandevistan_field"));
        public static final StreamCodec<ByteBuf, SandevistanField> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SandevistanField::owner, ByteBufCodecs.BOOL, SandevistanField::active,
                ByteBufCodecs.FLOAT, SandevistanField::radius, ByteBufCodecs.VAR_INT, SandevistanField::slowdown,
                ByteBufCodecs.VAR_INT, SandevistanField::ticksLeft, SandevistanField::new);

        @Override
        public Type<SandevistanField> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(ToggleImplant.TYPE, ToggleImplant.CODEC, ModNetwork::onToggle);
        registrar.playToServer(OpenCrafting.TYPE, OpenCrafting.CODEC, ModNetwork::onOpenCrafting);
        registrar.playToServer(MonowireFire.TYPE, MonowireFire.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Grapple.fireOrRetract(player);
        });
        registrar.playToServer(MonowireRelease.TYPE, MonowireRelease.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Grapple.release(player);
        });
        registrar.playToServer(MonowireClimb.TYPE, MonowireClimb.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Grapple.climb(player, payload.up(), payload.playSound());
        });
        registrar.playToServer(ArmCannonFire.TYPE, ArmCannonFire.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) ArmCannon.fire(player);
        });
        registrar.playToServer(ArcCannonFire.TYPE, ArcCannonFire.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) com.benjaamonti.ripperdoc.cannon.ArcCannon.fire(player);
        });
        registrar.playToServer(ArmCannonCycle.TYPE, ArmCannonCycle.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) ArmCannon.cycle(player);
        });
        registrar.playToServer(ArmCannonMagazine.TYPE, ArmCannonMagazine.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) ArmCannon.openMagazine(player);
        });
        registrar.playToServer(SandevistanToggle.TYPE, SandevistanToggle.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) com.benjaamonti.ripperdoc.implant.Sandevistan.toggle(player);
        });
        registrar.playToClient(Dodged.TYPE, Dodged.CODEC, (payload, context) -> ClientHandlers.dodged());
        registrar.playToClient(SandevistanField.TYPE, SandevistanField.CODEC, (payload, context) -> ClientHandlers.sandevistan(payload));
    }

    private static void onToggle(ToggleImplant payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        BodySlot[] slots = BodySlot.values();
        if (payload.slot() < 0 || payload.slot() >= slots.length) return;
        CyberwareManager.toggle(player, slots[payload.slot()], payload.index());
    }

    private static void onOpenCrafting(OpenCrafting payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) LimbEffects.openPortableCrafting(player);
    }

    /** Sends a message only if the player's client knows this mod's channel. */
    public static void sendIfListening(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /** Client-only work, kept out of reach of dedicated servers. */
    private static final class ClientHandlers {
        static void dodged() {
            com.benjaamonti.ripperdoc.client.HudNotifications.dodged();
        }

        static void sandevistan(SandevistanField payload) {
            com.benjaamonti.ripperdoc.client.SandevistanClient.receive(payload);
        }
    }
}
