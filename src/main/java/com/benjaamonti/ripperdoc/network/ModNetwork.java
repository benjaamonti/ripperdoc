package com.benjaamonti.ripperdoc.network;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cannon.ArcCannon;
import com.benjaamonti.ripperdoc.cannon.ArmCannon;
import com.benjaamonti.ripperdoc.cannon.ArmWeapon;
import com.benjaamonti.ripperdoc.cannon.MachineGun;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.grapple.Grapple;
import com.benjaamonti.ripperdoc.implant.LimbEffects;
import com.benjaamonti.ripperdoc.implant.Sandevistan;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** The few messages the client and server trade outside of synced data. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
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

    /** A key or click that asks the server to use one of the player's implants. */
    public record Action(Kind kind) implements CustomPacketPayload {
        public enum Kind {
            /** Open the fine manipulators' crafting grid. */
            OPEN_CRAFTING,
            /** Fire the monowire, or pull it back in. */
            MONOWIRE_FIRE,
            /** Let go of the anchored monowire. */
            MONOWIRE_RELEASE,
            /** Right-click with an empty hand: fire the arm cannon. */
            ARM_CANNON_FIRE,
            /** Right-click with an empty hand: fire the arc cannon. */
            ARC_CANNON_FIRE,
            /** Right-click held with an empty hand: fire one round from the arm machine gun. */
            MACHINE_GUN_FIRE,
            /** Select the next loaded magazine slot of the arm cannon or machine gun. */
            ARM_CANNON_CYCLE,
            /** Open the magazine of the arm cannon or machine gun. */
            ARM_CANNON_MAGAZINE,
            /** Switch the Sandevistan on or off. */
            SANDEVISTAN_TOGGLE;

            private final Action payload = new Action(this);

            public Action payload() {
                return payload;
            }
        }

        public static final Type<Action> TYPE = new Type<>(Ripperdoc.id("action"));
        public static final StreamCodec<ByteBuf, Action> CODEC = ByteBufCodecs.idMapper(i -> Kind.values()[i], Kind::ordinal)
                .map(Kind::payload, Action::kind);

        @Override
        public Type<Action> type() {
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
        registrar.playToServer(Action.TYPE, Action.CODEC, ModNetwork::onAction);
        registrar.playToServer(MonowireClimb.TYPE, MonowireClimb.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Grapple.climb(player, payload.up(), payload.playSound());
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

    /** Every action checks on the server that the player has the implant and can use it. */
    private static void onAction(Action payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) return;
        switch (payload.kind()) {
            case OPEN_CRAFTING -> LimbEffects.openPortableCrafting(player);
            case MONOWIRE_FIRE -> Grapple.fireOrRetract(player);
            case MONOWIRE_RELEASE -> Grapple.release(player);
            case ARM_CANNON_FIRE -> swingIfFired(player, ArmCannon.fire(player) == ArmCannon.Shot.FIRED);
            case ARC_CANNON_FIRE -> swingIfFired(player, ArcCannon.fire(player) == ArcCannon.Shot.FIRED);
            case MACHINE_GUN_FIRE -> swingIfFired(player, MachineGun.fire(player) == ArmCannon.Shot.FIRED);
            case ARM_CANNON_CYCLE -> ArmWeapon.cycle(player);
            case ARM_CANNON_MAGAZINE -> ArmWeapon.openMagazine(player);
            case SANDEVISTAN_TOGGLE -> Sandevistan.toggle(player);
        }
    }

    /** On 26.3 the client keeps its own swing to itself, so the server swings the arm for everyone else to see. */
    private static void swingIfFired(ServerPlayer player, boolean fired) {
        //? if >=26.3 {
        /*if (fired) player.swing(InteractionHand.MAIN_HAND);
        *///?}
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
