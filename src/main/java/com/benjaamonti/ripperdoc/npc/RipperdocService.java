package com.benjaamonti.ripperdoc.npc;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.cyberware.Wear;
import com.benjaamonti.ripperdoc.registry.ModSounds;
import com.benjaamonti.ripperdoc.surgery.SurgeryPlan;
import io.netty.buffer.ByteBuf;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * A ripperdoc's install service. Talking to one with an implant in hand gets a quote: the price
 * in emeralds, the humanity it costs and what comes out to make room. Paying puts it in on the
 * spot, no machines needed, and leaves the patient woozy for a few seconds.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class RipperdocService {
    /** How close the patient has to stand. */
    public static final double REACH = 6.0;

    private RipperdocService() {}

    public enum Result {
        OK, GONE, BROKEN, CANT_INSTALL, UNSAFE, CANT_AFFORD
    }

    /** What an install would take and leave. {@code refusal} is set when the ripperdoc won't do it. */
    public record Estimate(Result result, @Nullable Component refusal, int price, int humanityNow, int humanityAfter,
                           int maxHumanity, List<ItemStack> returned, @Nullable SurgeryPlan.Outcome outcome) {}

    /** The quote shown to the player. */
    public record Quote(int npcId, boolean mainHand, ItemStack implant, int price, int humanityNow, int humanityAfter,
                        int maxHumanity, List<ItemStack> returned) implements CustomPacketPayload {
        public static final Type<Quote> TYPE = new Type<>(Ripperdoc.id("ripperdoc_quote"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Quote> CODEC = StreamCodec.of((buf, quote) -> {
            buf.writeVarInt(quote.npcId());
            buf.writeBoolean(quote.mainHand());
            ItemStack.STREAM_CODEC.encode(buf, quote.implant());
            buf.writeVarInt(quote.price());
            buf.writeInt(quote.humanityNow());
            buf.writeInt(quote.humanityAfter());
            buf.writeVarInt(quote.maxHumanity());
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, quote.returned());
        }, buf -> new Quote(buf.readVarInt(), buf.readBoolean(), ItemStack.STREAM_CODEC.decode(buf), buf.readVarInt(),
                buf.readInt(), buf.readInt(), buf.readVarInt(), ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf)));

        @Override
        public Type<Quote> type() {
            return TYPE;
        }
    }

    /** The player pays for the quoted install. */
    public record Accept(int npcId, boolean mainHand) implements CustomPacketPayload {
        public static final Type<Accept> TYPE = new Type<>(Ripperdoc.id("ripperdoc_accept"));
        public static final StreamCodec<ByteBuf, Accept> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Accept::npcId, ByteBufCodecs.BOOL, Accept::mainHand, Accept::new);

        @Override
        public Type<Accept> type() {
            return TYPE;
        }
    }

    /** What a ripperdoc charges to put an implant in. */
    public static int price(ItemStack stack) {
        if (!(stack.getItem() instanceof ImplantItem implant)) return 0;
        int base = Mth.clamp(3 + implant.humanityCost(stack) * 2, 3, 40);
        double multiplier = RipperdocConfig.RIPPERDOC_PRICE_MULTIPLIER.get();
        if (multiplier <= 0) return 0;
        return Mth.clamp((int) Math.round(base * multiplier), 1, 64);
    }

    public static int emeralds(ServerPlayer player) {
        return player.getInventory().countItem(Items.EMERALD);
    }

    public static Estimate estimate(ServerPlayer player, RipperdocNpc npc, ItemStack held) {
        CyberwareData data = CyberwareManager.ensureInitialized(player);
        int now = data.humanity();
        int max = data.maxHumanity();
        if (!npc.isAlive() || npc.level() != player.level() || player.distanceTo(npc) > REACH) {
            return refuse(Result.GONE, Component.translatable("ripperdoc.npc.gone"), now, max);
        }
        if (!(held.getItem() instanceof ImplantItem implant) || implant.isNatural()) {
            return refuse(Result.CANT_INSTALL, Component.translatable("ripperdoc.npc.not_an_implant"), now, max);
        }
        if (Wear.isBroken(held)) return refuse(Result.BROKEN, Component.translatable("ripperdoc.npc.broken"), now, max);

        SurgeryPlan.Outcome outcome = SurgeryPlan.simulate(data, List.of(), List.of(held.copyWithCount(1)), max);
        if (!outcome.failures().isEmpty()) {
            return refuse(Result.CANT_INSTALL, outcome.failures().get(0).reason().message(), now, max);
        }
        if (outcome.blocked() || !outcome.changes()) {
            return refuse(Result.UNSAFE, Component.translatable(
                    outcome.fatal() ? "ripperdoc.surgery.would_kill" : "ripperdoc.surgery.would_strand"), now, max);
        }
        int price = price(held);
        Result result = emeralds(player) >= price ? Result.OK : Result.CANT_AFFORD;
        return new Estimate(result, null, price, now, outcome.humanity(), max, outcome.returned(), outcome);
    }

    private static Estimate refuse(Result result, Component why, int now, int max) {
        return new Estimate(result, why, 0, now, now, max, List.of(), null);
    }

    /** Sends the player a quote for the implant in their hand, or tells them why not. */
    public static void offerQuote(ServerPlayer player, RipperdocNpc npc, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        Estimate estimate = estimate(player, npc, held);
        if (estimate.refusal() != null) {
            npc.playSound(net.minecraft.sounds.SoundEvents.WANDERING_TRADER_NO, 1.0f, 1.0f);
            player.displayClientMessage(Component.translatable("ripperdoc.npc.refuses", estimate.refusal()), true);
            return;
        }
        PacketDistributor.sendToPlayer(player, new Quote(npc.getId(), hand == InteractionHand.MAIN_HAND,
                held.copyWithCount(1), estimate.price(), estimate.humanityNow(), estimate.humanityAfter(),
                estimate.maxHumanity(), estimate.returned()));
    }

    /** Takes the emeralds and puts the implant in. Checks everything again, since time has passed. */
    public static Result install(ServerPlayer player, RipperdocNpc npc, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        Estimate estimate = estimate(player, npc, held);
        if (estimate.result() != Result.OK) {
            if (estimate.refusal() != null) {
                player.displayClientMessage(Component.translatable("ripperdoc.npc.refuses", estimate.refusal()), true);
            } else if (estimate.result() == Result.CANT_AFFORD) {
                player.displayClientMessage(Component.translatable("ripperdoc.npc.cant_afford", estimate.price()), true);
            }
            return estimate.result();
        }
        int price = estimate.price();
        if (price > 0) {
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.EMERALD), price,
                    player.inventoryMenu.getCraftSlots());
        }
        Component name = held.getHoverName();
        CyberwareData data = CyberwareManager.ensureInitialized(player);
        data.setInstalledFrom(estimate.outcome().body());
        CyberwareManager.refresh(player);
        held.shrink(1);
        for (ItemStack back : estimate.returned()) {
            ItemStack copy = back.copy();
            if (!copy.isEmpty() && !player.getInventory().add(copy)) player.drop(copy, false);
        }
        npc.recordSale();
        player.containerMenu.broadcastChanges();
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
        player.level().playSound(null, npc.getX(), npc.getY(), npc.getZ(), ModSounds.SURGERY_CUT.get(), SoundSource.NEUTRAL, 0.8f, 1.0f);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.SURGERY_DONE.get(),
                SoundSource.PLAYERS, 1.0f, 1.0f);
        player.displayClientMessage(Component.translatable("ripperdoc.npc.installed", name, price), true);
        return Result.OK;
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToClient(Quote.TYPE, Quote.CODEC, (payload, context) -> ClientHandlers.quote(payload));
        registrar.playToServer(Accept.TYPE, Accept.CODEC, (payload, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.level().getEntity(payload.npcId()) instanceof RipperdocNpc npc) {
                install(player, npc, payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
            }
        });
    }

    /** Client-only work, kept out of reach of dedicated servers. */
    private static final class ClientHandlers {
        static void quote(Quote quote) {
            com.benjaamonti.ripperdoc.client.RipperdocQuoteScreen.open(quote);
        }
    }
}
