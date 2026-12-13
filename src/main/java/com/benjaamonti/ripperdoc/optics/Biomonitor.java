package com.benjaamonti.ripperdoc.optics;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.netrun.Netrunning;
import com.benjaamonti.ripperdoc.registry.ModItems;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The biomonitor reads whatever its user looks at. Health and armor are already known to the
 * client; hunger, effects and implants come from the server, which checks the biomonitor is
 * working and the target is in sight. For players it also reads their humanity and how close
 * they are to cyberpsychosis, so you can tell who is about to snap.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class Biomonitor {
    public static final double RANGE = 32.0;

    private Biomonitor() {}

    /** The user asks for a reading of an entity. */
    public record Scan(int entityId) implements CustomPacketPayload {
        public static final Type<Scan> TYPE = new Type<>(Ripperdoc.id("biomonitor_scan"));
        public static final StreamCodec<ByteBuf, Scan> CODEC = ByteBufCodecs.VAR_INT.map(Scan::new, Scan::entityId);

        @Override
        public Type<Scan> type() {
            return TYPE;
        }
    }

    /** One active effect: its id, level (from 0) and ticks left, or -1 for endless. */
    public record Effect(String id, int amplifier, int duration) {
        public static final StreamCodec<ByteBuf, Effect> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Effect::id, ByteBufCodecs.VAR_INT, Effect::amplifier,
                ByteBufCodecs.INT, Effect::duration, Effect::new);
    }

    /** A player's state of mind: humanity, its maximum and the cyberpsychosis level (0 when stable). */
    public record Mind(int humanity, int maxHumanity, int psychosis) {
        public static final StreamCodec<ByteBuf, Mind> CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, Mind::humanity, ByteBufCodecs.VAR_INT, Mind::maxHumanity,
                ByteBufCodecs.VAR_INT, Mind::psychosis, Mind::new);
    }

    /**
     * A reading. Food and saturation are -1 for anything that isn't a player, and only players
     * have a mind to read.
     */
    public record Report(int entityId, int food, float saturation, List<Effect> effects, List<ItemStack> implants,
            Optional<Mind> mind) implements CustomPacketPayload {
        public static final Type<Report> TYPE = new Type<>(Ripperdoc.id("biomonitor_report"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Report> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Report::entityId,
                ByteBufCodecs.INT, Report::food,
                ByteBufCodecs.FLOAT, Report::saturation,
                Effect.CODEC.apply(ByteBufCodecs.list(64)), Report::effects,
                ItemStack.OPTIONAL_LIST_STREAM_CODEC, Report::implants,
                ByteBufCodecs.optional(Mind.CODEC), Report::mind,
                Report::new);

        @Override
        public Type<Report> type() {
            return TYPE;
        }
    }

    /** What the biomonitor reads off a target, or null if it can't see it. */
    @Nullable
    public static Report read(ServerPlayer player, @Nullable Entity entity) {
        if (!Implants.isActive(player, ModItems.BIOMONITOR)) return null;
        if (!(entity instanceof LivingEntity target) || !target.isAlive() || target == player) return null;
        if (target.level() != player.level() || player.distanceTo(target) > RANGE || !player.hasLineOfSight(target)) return null;

        List<Effect> effects = new ArrayList<>();
        for (MobEffectInstance effect : target.getActiveEffects()) {
            var key = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
            if (key == null) continue;
            effects.add(new Effect(key.toString(), effect.getAmplifier(), effect.isInfiniteDuration() ? -1 : effect.getDuration()));
            if (effects.size() == 64) break;
        }
        int food = -1;
        float saturation = -1;
        Optional<Mind> mind = Optional.empty();
        if (target instanceof Player other) {
            food = other.getFoodData().getFoodLevel();
            saturation = other.getFoodData().getSaturationLevel();
            CyberwareData data = CyberwareManager.data(other);
            mind = Optional.of(new Mind(data.humanity(), data.maxHumanity(), data.psychosisLevel()));
        }
        List<ItemStack> implants = new ArrayList<>();
        for (ItemStack stack : Netrunning.implants(target)) implants.add(stack.copyWithCount(1));
        if (target.hasData(com.benjaamonti.ripperdoc.registry.ModAttachments.PET_CYBERWARE)) {
            for (var implant : com.benjaamonti.ripperdoc.pet.PetImplants.get(target).implants()) {
                implants.add(new ItemStack(com.benjaamonti.ripperdoc.pet.PetImplantItem.byImplant(implant)));
            }
        }
        return new Report(target.getId(), food, saturation, effects, implants, mind);
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(Scan.TYPE, Scan.CODEC, (payload, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Report report = read(player, player.level().getEntity(payload.entityId()));
            if (report != null) PacketDistributor.sendToPlayer(player, report);
        });
        registrar.playToClient(Report.TYPE, Report.CODEC, (payload, context) -> ClientHandlers.report(payload));
    }

    /** Client-only work, kept out of reach of dedicated servers. */
    private static final class ClientHandlers {
        static void report(Report report) {
            com.benjaamonti.ripperdoc.client.BiomonitorHud.receive(report);
        }
    }
}
