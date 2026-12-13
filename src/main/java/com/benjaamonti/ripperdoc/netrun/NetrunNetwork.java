package com.benjaamonti.ripperdoc.netrun;

import com.benjaamonti.ripperdoc.Ripperdoc;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Messages for quickhacks, breaches and trace-backs. */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NetrunNetwork {
    private NetrunNetwork() {}

    /** The hacker looked at a target and pressed the netrunning key. */
    public record Scan(int entityId) implements CustomPacketPayload {
        public static final Type<Scan> TYPE = new Type<>(Ripperdoc.id("netrun_scan"));
        public static final StreamCodec<ByteBuf, Scan> CODEC = ByteBufCodecs.VAR_INT.map(Scan::new, Scan::entityId);

        @Override
        public Type<Scan> type() {
            return TYPE;
        }
    }

    /** One quickhack the menu offers, with what it costs right now. */
    public record Option(String hack, int ram, boolean available) {
        public static final StreamCodec<ByteBuf, Option> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Option::hack, ByteBufCodecs.VAR_INT, Option::ram, ByteBufCodecs.BOOL, Option::available,
                Option::new);
    }

    /** The quickhack menu for a target. Implants are listed only once a breach exposed them. */
    public record Menu(int entityId, String targetName, int ram, int maxRam, List<Option> options, List<ItemStack> implants)
            implements CustomPacketPayload {
        public static final Type<Menu> TYPE = new Type<>(Ripperdoc.id("netrun_menu"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Menu> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Menu::entityId,
                ByteBufCodecs.STRING_UTF8, Menu::targetName,
                ByteBufCodecs.VAR_INT, Menu::ram,
                ByteBufCodecs.VAR_INT, Menu::maxRam,
                Option.CODEC.apply(ByteBufCodecs.list()), Menu::options,
                ItemStack.OPTIONAL_LIST_STREAM_CODEC, Menu::implants,
                Menu::new);

        @Override
        public Type<Menu> type() {
            return TYPE;
        }
    }

    /** Run a quickhack on a target. The implant index only matters for a shutdown. */
    public record Cast(int entityId, String hack, int implant) implements CustomPacketPayload {
        public static final Type<Cast> TYPE = new Type<>(Ripperdoc.id("netrun_cast"));
        public static final StreamCodec<ByteBuf, Cast> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Cast::entityId, ByteBufCodecs.STRING_UTF8, Cast::hack, ByteBufCodecs.VAR_INT, Cast::implant,
                Cast::new);

        @Override
        public Type<Cast> type() {
            return TYPE;
        }
    }

    /** The victim of an intrusion traces it back. */
    public record Trace() implements CustomPacketPayload {
        public static final Trace INSTANCE = new Trace();
        public static final Type<Trace> TYPE = new Type<>(Ripperdoc.id("netrun_trace"));
        public static final StreamCodec<ByteBuf, Trace> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<Trace> type() {
            return TYPE;
        }
    }

    /** What the HUD shows about an upload: 0 nothing, 1 ours going out, 2 someone else's coming in. */
    public record Status(int role, String hack, String other, float progress) implements CustomPacketPayload {
        public static final int NONE = 0, OUTGOING = 1, INCOMING = 2;
        public static final Status CLEAR = new Status(NONE, "", "", 0);
        public static final Type<Status> TYPE = new Type<>(Ripperdoc.id("netrun_status"));
        public static final StreamCodec<ByteBuf, Status> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Status::role, ByteBufCodecs.STRING_UTF8, Status::hack,
                ByteBufCodecs.STRING_UTF8, Status::other, ByteBufCodecs.FLOAT, Status::progress, Status::new);

        @Override
        public Type<Status> type() {
            return TYPE;
        }
    }

    /** Opens the breach puzzle on the hacker's screen. */
    public record BreachStart(int session, List<String> grid, List<List<String>> daemons, int buffer, int ticks)
            implements CustomPacketPayload {
        public static final Type<BreachStart> TYPE = new Type<>(Ripperdoc.id("netrun_breach_start"));
        public static final StreamCodec<ByteBuf, BreachStart> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, BreachStart::session,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), BreachStart::grid,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).apply(ByteBufCodecs.list()), BreachStart::daemons,
                ByteBufCodecs.VAR_INT, BreachStart::buffer,
                ByteBufCodecs.VAR_INT, BreachStart::ticks,
                BreachStart::new);

        @Override
        public Type<BreachStart> type() {
            return TYPE;
        }
    }

    /** The hacker's picks in the breach puzzle. */
    public record BreachSubmit(int session, List<Integer> path) implements CustomPacketPayload {
        public static final Type<BreachSubmit> TYPE = new Type<>(Ripperdoc.id("netrun_breach_submit"));
        public static final StreamCodec<ByteBuf, BreachSubmit> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, BreachSubmit::session,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(BreachPuzzle.SIZE * BreachPuzzle.SIZE)), BreachSubmit::path,
                BreachSubmit::new);

        @Override
        public Type<BreachSubmit> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(Scan.TYPE, Scan.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Netrunning.openMenu(player, living(player, payload.entityId()));
        });
        registrar.playToServer(Cast.TYPE, Cast.CODEC, (payload, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Quickhack hack = Quickhack.byId(payload.hack());
            if (hack != null) Netrunning.castAndReport(player, living(player, payload.entityId()), hack, payload.implant());
        });
        registrar.playToServer(Trace.TYPE, Trace.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Netrunning.traceAndReport(player);
        });
        registrar.playToServer(BreachSubmit.TYPE, BreachSubmit.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) Netrunning.submitBreach(player, payload.session(), payload.path());
        });
        registrar.playToClient(Menu.TYPE, Menu.CODEC, (payload, context) -> ClientHandlers.menu(payload));
        registrar.playToClient(Status.TYPE, Status.CODEC, (payload, context) -> ClientHandlers.status(payload));
        registrar.playToClient(BreachStart.TYPE, BreachStart.CODEC, (payload, context) -> ClientHandlers.breach(payload));
    }

    private static LivingEntity living(ServerPlayer player, int id) {
        Entity entity = player.level().getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }

    /** Client-only work, kept out of reach of dedicated servers. */
    private static final class ClientHandlers {
        static void menu(Menu menu) {
            com.benjaamonti.ripperdoc.client.NetrunClient.openMenu(menu);
        }

        static void status(Status status) {
            com.benjaamonti.ripperdoc.client.NetrunClient.status(status);
        }

        static void breach(BreachStart start) {
            com.benjaamonti.ripperdoc.client.NetrunClient.openBreach(start);
        }
    }
}
