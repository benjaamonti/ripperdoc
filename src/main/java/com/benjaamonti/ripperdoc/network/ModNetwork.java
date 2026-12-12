package com.benjaamonti.ripperdoc.network;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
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

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(ToggleImplant.TYPE, ToggleImplant.CODEC, ModNetwork::onToggle);
        registrar.playToServer(OpenCrafting.TYPE, OpenCrafting.CODEC, ModNetwork::onOpenCrafting);
        registrar.playToClient(Dodged.TYPE, Dodged.CODEC, (payload, context) -> ClientHandlers.dodged());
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
    }
}
