package com.benjaamonti.ripperdoc.netrun;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.BodySlot;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.ImplantItem;
import com.benjaamonti.ripperdoc.implant.Implants;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModDataComponents;
import com.benjaamonti.ripperdoc.registry.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Netrunning from a cyberdeck: quickhacks upload over a moment while the hacker keeps the target
 * in sight, ICE can slow or stop them, and a player under attack sees it coming and can trace it
 * back. A breach is a puzzle whose solved daemons take down ICE, expose the target's implants so
 * one can be shut down, or crash all of them for a few seconds.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID)
public final class Netrunning {
    public enum Result {
        STARTED, NO_CYBERDECK, NO_RAM, BUSY, NO_TARGET, OUT_OF_REACH, NOT_IMPLANTED, MISSING_SYSTEM, PVP_DISABLED, NOT_EXPOSED;

        public MutableComponent message() {
            return Component.translatable("ripperdoc.netrun." + name().toLowerCase());
        }
    }

    public enum TraceResult { CUT, REVEALED, NOTHING, NO_GEAR }

    /** How long a breach keeps ICE down or the system exposed, in ticks. */
    public static final int BREACH_TICKS = 60 * 20;
    /** How long the crash daemon shuts implants down, in seconds. */
    public static final int CRASH_SECONDS = 8;
    /** RAM a trace-back costs to cut an upload off. */
    public static final int TRACE_RAM = 2;
    /** Extra RAM from each ramdeck. */
    public static final int RAMDECK_RAM = 4;
    /** Extra RAM from a neural processor. */
    public static final int NEURAL_PROCESSOR_RAM = 2;
    /** How long a traced hacker glows. */
    private static final int TRACE_GLOW_TICKS = 15 * 20;
    private static final int EFFECT_TICKS = Quickhack.JAM_SECONDS * 20;
    private static final double PING_RADIUS = 16.0;

    /** An upload in progress. */
    public static final class Upload {
        final ServerPlayer hacker;
        final LivingEntity target;
        final Quickhack hack;
        final int implant;
        final boolean iceDown;
        final int total;
        int done;

        Upload(ServerPlayer hacker, LivingEntity target, Quickhack hack, int implant, boolean iceDown, int total) {
            this.hacker = hacker;
            this.target = target;
            this.hack = hack;
            this.implant = implant;
            this.iceDown = iceDown;
            this.total = Math.max(1, total);
        }

        public int total() {
            return total;
        }
    }

    /** A breach puzzle waiting for the hacker's answer. */
    public static final class Breach {
        final int session;
        final ServerPlayer hacker;
        final LivingEntity target;
        final BreachPuzzle puzzle;
        final boolean iceDown;
        final long started;
        final long deadline;

        Breach(int session, ServerPlayer hacker, LivingEntity target, BreachPuzzle puzzle, boolean iceDown, long started, long deadline) {
            this.session = session;
            this.hacker = hacker;
            this.target = target;
            this.puzzle = puzzle;
            this.iceDown = iceDown;
            this.started = started;
            this.deadline = deadline;
        }

        public int session() {
            return session;
        }

        public BreachPuzzle puzzle() {
            return puzzle;
        }
    }

    /** What a breach left open on a target, for the hacker who did it. */
    private record Exposure(UUID hacker, long iceDownUntil, long exposedUntil) {}

    private static final Map<UUID, Upload> UPLOADS = new HashMap<>();
    private static final Map<UUID, Breach> BREACHES = new HashMap<>();
    private static final Map<UUID, Exposure> EXPOSED = new HashMap<>();
    private static int nextSession = 1;

    private Netrunning() {}

    // ---- RAM ----

    /** RAM a plain cyberdeck holds. */
    public static int maxRam() {
        return RipperdocConfig.CYBERDECK_RAM.get();
    }

    /** RAM the player's cyberdeck holds, with ramdecks and a neural processor added. */
    public static int maxRam(Player player) {
        return maxRam() + RAMDECK_RAM * installed(player, ModItems.RAMDECK.get())
                + NEURAL_PROCESSOR_RAM * Math.min(1, installed(player, ModItems.NEURAL_PROCESSOR.get()));
    }

    private static int installed(Player player, net.minecraft.world.item.Item item) {
        CyberwareData data = CyberwareManager.data(player);
        return data.isInitialized() ? data.countInstalled(item) : 0;
    }

    /** RAM left in the player's cyberdeck. */
    public static int ram(Player player) {
        int max = maxRam(player);
        ItemStack deck = deck(player);
        if (deck.isEmpty()) return 0;
        return Math.max(0, Math.min(max, deck.getOrDefault(ModDataComponents.RAM.get(), max)));
    }

    public static void setRam(Player player, int ram) {
        ItemStack deck = deck(player);
        if (deck.isEmpty()) return;
        if (ram >= maxRam(player)) deck.remove(ModDataComponents.RAM.get());
        else deck.set(ModDataComponents.RAM.get(), Math.max(0, ram));
    }

    /** The player's installed cyberdeck, or empty. */
    public static ItemStack deck(Player player) {
        CyberwareData data = CyberwareManager.data(player);
        return data.isInitialized() ? data.findInstalled(ModItems.CYBERDECK.get()) : ItemStack.EMPTY;
    }

    /** A powered cyberdeck gets RAM back over time; each powered ramdeck adds one more. */
    public static void regenerateRam(ServerPlayer player, ItemStack deck, boolean active) {
        if (!active) return;
        int ram = ram(player);
        int max = maxRam(player);
        if (ram >= max) return;
        if (player.level().getGameTime() / 20 % RipperdocConfig.RAM_REGEN_SECONDS.get() != 0) return;
        setRam(player, Math.min(max, ram + 1 + Implants.active(player, ModItems.RAMDECK)));
        player.syncData(ModAttachments.CYBERWARE);
    }

    private static boolean spendRam(ServerPlayer player, int cost) {
        if (player.getAbilities().instabuild) return true;
        int ram = ram(player);
        if (ram < cost) return false;
        setRam(player, ram - cost);
        player.syncData(ModAttachments.CYBERWARE);
        return true;
    }

    // ---- Targets ----

    /** The implants a target carries, natural organs left out. */
    public static List<ItemStack> implants(LivingEntity target) {
        List<ItemStack> result = new ArrayList<>();
        if (target instanceof Player player) {
            CyberwareData data = CyberwareManager.data(player);
            if (!data.isInitialized()) return result;
            for (CyberwareData.Entry entry : data.entries()) {
                if (entry.stack().getItem() instanceof ImplantItem implant && !implant.isNatural()) result.add(entry.stack());
            }
        } else if (target instanceof Chromed chromed) {
            for (ItemStack stack : chromed.implants()) {
                if (stack.getItem() instanceof ImplantItem implant && !implant.isNatural()) result.add(stack);
            }
        }
        return result;
    }

    public static boolean isImplanted(LivingEntity target) {
        return !implants(target).isEmpty();
    }

    private static boolean hasSystem(LivingEntity target, Set<BodySlot> systems) {
        if (systems.isEmpty()) return true;
        for (ItemStack stack : implants(target)) {
            if (stack.getItem() instanceof ImplantItem implant && systems.contains(implant.slot())) return true;
        }
        return false;
    }

    /** Implants a shutdown can pick: a player's implants that don't replace a body part. */
    public static List<ItemStack> shutdownCandidates(LivingEntity target) {
        if (!(target instanceof Player)) return List.of();
        return implants(target).stream()
                .filter(stack -> stack.getItem() instanceof ImplantItem implant && implant.essential() == null)
                .toList();
    }

    private static boolean inReach(ServerPlayer hacker, LivingEntity target) {
        int range = RipperdocConfig.NETRUN_RANGE.get();
        return target.level() == hacker.level()
                && hacker.distanceToSqr(target) <= (double) range * range
                && hacker.hasLineOfSight(target);
    }

    private static boolean isTargetable(ServerPlayer hacker, @Nullable LivingEntity target) {
        return target != null && target != hacker && target.isAlive() && !target.isRemoved() && !target.isSpectator();
    }

    private static boolean pvpAllowed(ServerPlayer hacker, LivingEntity target) {
        if (!(target instanceof Player victim)) return true;
        return RipperdocConfig.NETRUN_PVP.get() && hacker.canHarmPlayer(victim);
    }

    private static long now(LivingEntity entity) {
        return entity.level().getGameTime();
    }

    private static boolean iceDown(ServerPlayer hacker, LivingEntity target) {
        Exposure exposure = EXPOSED.get(target.getUUID());
        return exposure != null && exposure.hacker().equals(hacker.getUUID()) && now(target) < exposure.iceDownUntil();
    }

    public static boolean isExposed(ServerPlayer hacker, LivingEntity target) {
        Exposure exposure = EXPOSED.get(target.getUUID());
        return exposure != null && exposure.hacker().equals(hacker.getUUID()) && now(target) < exposure.exposedUntil();
    }

    /** What a quickhack costs this hacker: an exposed system takes one RAM less. */
    public static int cost(ServerPlayer hacker, LivingEntity target, Quickhack hack) {
        return Math.max(1, hack.ram() - (isExposed(hacker, target) ? 1 : 0));
    }

    /** Checks everything but RAM; returns null if the quickhack can run. */
    @Nullable
    private static Result check(ServerPlayer hacker, @Nullable LivingEntity target, Quickhack hack, int implant) {
        if (!Implants.isActive(hacker, ModItems.CYBERDECK)) return Result.NO_CYBERDECK;
        if (!isTargetable(hacker, target)) return Result.NO_TARGET;
        if (!inReach(hacker, target)) return Result.OUT_OF_REACH;
        if (!isImplanted(target)) return Result.NOT_IMPLANTED;
        if (!pvpAllowed(hacker, target)) return Result.PVP_DISABLED;
        if (!hasSystem(target, hack.systems())) return Result.MISSING_SYSTEM;
        if (hack == Quickhack.SHUTDOWN) {
            if (!(target instanceof Player)) return Result.MISSING_SYSTEM;
            if (!isExposed(hacker, target)) return Result.NOT_EXPOSED;
            if (implant < 0 || implant >= shutdownCandidates(target).size()) return Result.MISSING_SYSTEM;
        }
        return null;
    }

    // ---- Menu ----

    /** Sends the quickhack menu for the target, or tells the hacker why there is none. */
    public static void openMenu(ServerPlayer hacker, @Nullable LivingEntity target) {
        Result problem = check(hacker, target, Quickhack.PING, -1);
        if (problem != null) {
            hacker.displayClientMessage(problem.message().withStyle(ChatFormatting.RED), true);
            return;
        }
        int ram = hacker.getAbilities().instabuild ? maxRam(hacker) : ram(hacker);
        List<NetrunNetwork.Option> options = new ArrayList<>();
        for (Quickhack hack : Quickhack.values()) {
            if (hack == Quickhack.SHUTDOWN) continue;
            int cost = cost(hacker, target, hack);
            options.add(new NetrunNetwork.Option(hack.id(), cost, check(hacker, target, hack, -1) == null && cost <= ram));
        }
        List<ItemStack> exposed = isExposed(hacker, target)
                ? shutdownCandidates(target).stream().map(ItemStack::copy).toList()
                : List.of();
        ModNetwork.sendIfListening(hacker, new NetrunNetwork.Menu(target.getId(), target.getDisplayName().getString(),
                ram, maxRam(hacker), options, exposed));
    }

    // ---- Casting ----

    /** Starts a quickhack, or says why it can't. */
    public static Result cast(ServerPlayer hacker, @Nullable LivingEntity target, Quickhack hack, int implant) {
        Result problem = check(hacker, target, hack, implant);
        if (problem != null) return problem;
        if (UPLOADS.containsKey(hacker.getUUID()) || BREACHES.containsKey(hacker.getUUID())) return Result.BUSY;
        if (!spendRam(hacker, cost(hacker, target, hack))) return Result.NO_RAM;

        boolean iceDown = iceDown(hacker, target);
        int tier = iceDown ? Ice.NONE : Ice.tier(target);
        if (hack == Quickhack.BREACH) {
            startBreach(hacker, target, iceDown, tier);
        } else {
            Upload upload = new Upload(hacker, target, hack, implant, iceDown, Ice.uploadTicks(hack.uploadTicks(), tier));
            UPLOADS.put(hacker.getUUID(), upload);
            sendStatus(upload.hacker, upload.target, hack, 0);
        }
        return Result.STARTED;
    }

    static void castAndReport(ServerPlayer hacker, @Nullable LivingEntity target, Quickhack hack, int implant) {
        Result result = cast(hacker, target, hack, implant);
        if (result != Result.STARTED) hacker.displayClientMessage(result.message().withStyle(ChatFormatting.RED), true);
    }

    /** The upload the hacker is running, if any. */
    @Nullable
    public static Upload upload(Player hacker) {
        return UPLOADS.get(hacker.getUUID());
    }

    /** The breach puzzle the hacker is solving, if any. */
    @Nullable
    public static Breach breach(Player hacker) {
        return BREACHES.get(hacker.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<Upload> uploads = UPLOADS.values().iterator();
        List<Upload> finished = new ArrayList<>();
        while (uploads.hasNext()) {
            Upload upload = uploads.next();
            if (!stillConnected(upload.hacker, upload.target)) {
                uploads.remove();
                lost(upload.hacker, upload.target);
                continue;
            }
            upload.done++;
            if (upload.done >= upload.total) {
                uploads.remove();
                finished.add(upload);
            } else if (upload.done % 5 == 0) {
                sendStatus(upload.hacker, upload.target, upload.hack, upload.done / (float) upload.total);
            }
        }
        for (Upload upload : finished) complete(upload, upload.hacker.getRandom().nextFloat());

        Iterator<Breach> breaches = BREACHES.values().iterator();
        List<Breach> timedOut = new ArrayList<>();
        while (breaches.hasNext()) {
            Breach breach = breaches.next();
            if (!stillConnected(breach.hacker, breach.target)) {
                breaches.remove();
                lost(breach.hacker, breach.target);
                continue;
            }
            long time = now(breach.target);
            // A couple of seconds' grace for the answer to arrive.
            if (time > breach.deadline + 40) {
                breaches.remove();
                timedOut.add(breach);
            } else if (time % 5 == 0) {
                float progress = (time - breach.started) / (float) Math.max(1, breach.deadline - breach.started);
                sendStatus(breach.hacker, breach.target, Quickhack.BREACH, Math.min(1f, progress));
            }
        }
        for (Breach breach : timedOut) failBreach(breach);

        // Forget breaches that have worn off.
        long time = event.getServer().overworld().getGameTime();
        if (time % 20 == 0) {
            EXPOSED.values().removeIf(exposure -> Math.max(exposure.iceDownUntil(), exposure.exposedUntil()) <= time);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        UPLOADS.clear();
        BREACHES.clear();
        EXPOSED.clear();
    }

    private static boolean stillConnected(ServerPlayer hacker, LivingEntity target) {
        return !hacker.isRemoved() && hacker.isAlive() && isTargetable(hacker, target) && inReach(hacker, target);
    }

    private static void lost(ServerPlayer hacker, LivingEntity target) {
        hacker.displayClientMessage(Component.translatable("ripperdoc.netrun.lost").withStyle(ChatFormatting.RED), true);
        clearStatus(hacker, target);
    }

    /**
     * Finishes an upload: ICE may stop it, given a roll from 0 to 1, otherwise the quickhack runs.
     * Public so tests can pick the roll.
     */
    public static void complete(Upload upload, float roll) {
        UPLOADS.remove(upload.hacker.getUUID(), upload);
        clearStatus(upload.hacker, upload.target);
        int tier = upload.iceDown ? Ice.NONE : Ice.tier(upload.target);
        if (Ice.blocks(tier, roll)) {
            blocked(upload.hacker, upload.target, tier);
            return;
        }
        apply(upload.hacker, upload.target, upload.hack, upload.implant);
        upload.hacker.displayClientMessage(Component.translatable("ripperdoc.netrun.done", upload.hack.displayName())
                .withStyle(ChatFormatting.AQUA), true);
        upload.hacker.level().playSound(null, upload.target.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 0.6f, 1.8f);
    }

    private static void blocked(ServerPlayer hacker, LivingEntity target, int tier) {
        hacker.displayClientMessage(Component.translatable("ripperdoc.netrun.blocked").withStyle(ChatFormatting.RED), true);
        if (target instanceof ServerPlayer victim) {
            victim.displayClientMessage(Component.translatable("ripperdoc.netrun.you_blocked", hacker.getDisplayName())
                    .withStyle(ChatFormatting.GREEN), true);
        }
        if (tier >= Ice.BLACK) burn(hacker);
    }

    /** Black ICE strikes back: it hurts the hacker and marks them. */
    private static void burn(ServerPlayer hacker) {
        hacker.hurt(ModDamageTypes.source(hacker.level(), ModDamageTypes.BLACK_ICE), Ice.FEEDBACK_DAMAGE);
        hacker.addEffect(new MobEffectInstance(MobEffects.GLOWING, TRACE_GLOW_TICKS, 0, false, false));
        hacker.displayClientMessage(Component.translatable("ripperdoc.netrun.black_ice").withStyle(ChatFormatting.DARK_RED), true);
    }

    /**
     * A quickhack a mob uploaded lands: the target's ICE may stop it, and black ICE burns the mob that sent it.
     * A mob can't breach, so ICE is always up.
     */
    public static void mobHack(LivingEntity hacker, LivingEntity target, Quickhack hack, float roll) {
        int tier = Ice.tier(target);
        if (Ice.blocks(tier, roll)) {
            if (target instanceof ServerPlayer victim) {
                victim.displayClientMessage(Component.translatable("ripperdoc.netrun.you_blocked", hacker.getDisplayName())
                        .withStyle(ChatFormatting.GREEN), true);
            }
            if (tier >= Ice.BLACK) hacker.hurt(ModDamageTypes.source(hacker.level(), ModDamageTypes.BLACK_ICE), Ice.FEEDBACK_DAMAGE);
            return;
        }
        apply(hacker, target, hack, -1);
    }

    private static void apply(LivingEntity hacker, LivingEntity target, Quickhack hack, int implant) {
        switch (hack) {
            case PING -> {
                Predicate<LivingEntity> implanted = entity -> entity != hacker && isImplanted(entity);
                for (LivingEntity entity : target.level().getEntitiesOfClass(LivingEntity.class,
                        target.getBoundingBox().inflate(PING_RADIUS), implanted)) {
                    entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 10 * 20, 0, false, false));
                }
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 10 * 20, 0, false, false));
            }
            case REBOOT_OPTICS -> {
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, EFFECT_TICKS, 0));
                if (target instanceof Mob mob) mob.setTarget(null);
                jam(target, hack.systems(), Quickhack.JAM_SECONDS);
            }
            case CRIPPLE_MOVEMENT -> {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EFFECT_TICKS, 2));
                jam(target, hack.systems(), Quickhack.JAM_SECONDS);
            }
            case WEAPON_GLITCH -> {
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, EFFECT_TICKS, 1));
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, EFFECT_TICKS, 1));
                jam(target, hack.systems(), Quickhack.JAM_SECONDS);
            }
            case SHORT_CIRCUIT -> {
                float damage = Math.min(10, 2 + implants(target).size());
                target.hurt(ModDamageTypes.source(target.level(), ModDamageTypes.SHORT_CIRCUIT, hacker), damage);
                if (target instanceof ServerPlayer victim) {
                    CyberwareData data = CyberwareManager.data(victim);
                    data.setStoredEnergy(data.storedEnergy() * 7 / 10);
                    victim.syncData(ModAttachments.CYBERWARE);
                }
            }
            case OVERHEAT -> {
                target.igniteForSeconds(5);
                target.hurt(ModDamageTypes.source(target.level(), ModDamageTypes.SHORT_CIRCUIT, hacker), 2);
            }
            case SHUTDOWN -> {
                List<ItemStack> candidates = shutdownCandidates(target);
                if (implant >= 0 && implant < candidates.size() && target instanceof ServerPlayer victim) {
                    candidates.get(implant).set(ModDataComponents.JAMMED.get(), Quickhack.SHUTDOWN_SECONDS);
                    CyberwareManager.refresh(victim);
                }
            }
            case BREACH -> {
            }
        }
        if (target instanceof ServerPlayer victim) {
            victim.displayClientMessage(Component.translatable("ripperdoc.netrun.hit", hack.displayName())
                    .withStyle(ChatFormatting.RED), true);
        }
    }

    /** Shuts down a player's implants in the given body slots (all of them if empty) for a while. */
    private static void jam(LivingEntity target, Set<BodySlot> systems, int seconds) {
        if (!(target instanceof ServerPlayer victim)) return;
        boolean any = false;
        for (ItemStack stack : shutdownCandidates(victim)) {
            if (stack.getItem() instanceof ImplantItem implant && (systems.isEmpty() || systems.contains(implant.slot()))) {
                stack.set(ModDataComponents.JAMMED.get(), Math.max(seconds, stack.getOrDefault(ModDataComponents.JAMMED.get(), 0)));
                any = true;
            }
        }
        if (any) CyberwareManager.refresh(victim);
    }

    // ---- Breach ----

    private static void startBreach(ServerPlayer hacker, LivingEntity target, boolean iceDown, int tier) {
        BreachPuzzle puzzle = BreachPuzzle.generate(hacker.getRandom());
        long start = now(target);
        int ticks = Ice.breachSeconds(tier) * 20;
        Breach breach = new Breach(nextSession++, hacker, target, puzzle, iceDown, start, start + ticks);
        BREACHES.put(hacker.getUUID(), breach);
        ModNetwork.sendIfListening(hacker, new NetrunNetwork.BreachStart(breach.session, puzzle.grid(), puzzle.daemons(),
                BreachPuzzle.BUFFER, ticks));
        sendStatus(hacker, target, Quickhack.BREACH, 0);
    }

    /** The hacker's answer to the breach puzzle. Returns which daemons ran, or null if there was no such breach. */
    @Nullable
    public static boolean[] submitBreach(ServerPlayer hacker, int session, List<Integer> path) {
        Breach breach = BREACHES.get(hacker.getUUID());
        if (breach == null || breach.session != session) return null;
        BREACHES.remove(hacker.getUUID());
        clearStatus(hacker, breach.target);

        boolean late = now(breach.target) > breach.deadline + 40;
        boolean[] solved = !late && BreachPuzzle.isLegal(path, BreachPuzzle.BUFFER)
                ? breach.puzzle.solved(path)
                : new boolean[breach.puzzle.daemons().size()];
        boolean any = false;
        for (boolean daemon : solved) any |= daemon;
        if (!any || !stillConnected(hacker, breach.target)) {
            failBreach(breach);
            return solved;
        }

        LivingEntity target = breach.target;
        long time = now(target);
        Exposure old = EXPOSED.get(target.getUUID());
        boolean sameHacker = old != null && old.hacker().equals(hacker.getUUID());
        long iceUntil = sameHacker ? old.iceDownUntil() : 0;
        long exposedUntil = sameHacker ? old.exposedUntil() : 0;
        if (solved[BreachPuzzle.ICE_DOWN]) iceUntil = time + BREACH_TICKS;
        if (solved[BreachPuzzle.EXPOSE]) exposedUntil = time + BREACH_TICKS;
        if (iceUntil > time || exposedUntil > time) {
            EXPOSED.put(target.getUUID(), new Exposure(hacker.getUUID(), iceUntil, exposedUntil));
        }
        if (solved[BreachPuzzle.CRASH]) {
            jam(target, Set.of(), CRASH_SECONDS);
            if (target instanceof Mob mob) {
                mob.setTarget(null);
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CRASH_SECONDS * 20, 4));
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, CRASH_SECONDS * 20, 1));
            }
        }
        hacker.displayClientMessage(Component.translatable("ripperdoc.netrun.breached", target.getDisplayName())
                .withStyle(ChatFormatting.AQUA), true);
        if (target instanceof ServerPlayer victim) {
            victim.displayClientMessage(Component.translatable("ripperdoc.netrun.you_breached").withStyle(ChatFormatting.RED), true);
        }
        return solved;
    }

    private static void failBreach(Breach breach) {
        clearStatus(breach.hacker, breach.target);
        breach.hacker.displayClientMessage(Component.translatable("ripperdoc.netrun.breach_failed").withStyle(ChatFormatting.RED), true);
        int tier = breach.iceDown ? Ice.NONE : Ice.tier(breach.target);
        if (tier >= Ice.BLACK && !breach.hacker.isRemoved()) burn(breach.hacker);
    }

    // ---- Trace-back ----

    /**
     * The victim of an intrusion traces it back. With a cyberdeck or ICE, the hacker is marked and
     * named; with a cyberdeck and enough RAM the connection is also cut.
     */
    public static TraceResult trace(ServerPlayer victim) {
        ServerPlayer hacker = null;
        for (Upload upload : UPLOADS.values()) {
            if (upload.target == victim) hacker = upload.hacker;
        }
        for (Breach breach : BREACHES.values()) {
            if (breach.target == victim) hacker = breach.hacker;
        }
        if (hacker == null) return TraceResult.NOTHING;
        boolean hasDeck = Implants.isActive(victim, ModItems.CYBERDECK);
        if (!hasDeck && Ice.tier(victim) == Ice.NONE) return TraceResult.NO_GEAR;

        hacker.addEffect(new MobEffectInstance(MobEffects.GLOWING, TRACE_GLOW_TICKS, 0, false, false));
        victim.sendSystemMessage(Component.translatable("ripperdoc.netrun.traced", hacker.getDisplayName(),
                (int) Math.sqrt(victim.distanceToSqr(hacker))).withStyle(ChatFormatting.GOLD));
        hacker.displayClientMessage(Component.translatable("ripperdoc.netrun.you_were_traced").withStyle(ChatFormatting.RED), true);

        if (hasDeck && spendRam(victim, TRACE_RAM)) {
            UPLOADS.remove(hacker.getUUID());
            BREACHES.remove(hacker.getUUID());
            clearStatus(hacker, victim);
            hacker.displayClientMessage(Component.translatable("ripperdoc.netrun.cut_off").withStyle(ChatFormatting.RED), true);
            return TraceResult.CUT;
        }
        return TraceResult.REVEALED;
    }

    static void traceAndReport(ServerPlayer victim) {
        TraceResult result = trace(victim);
        if (result == TraceResult.NOTHING || result == TraceResult.NO_GEAR) {
            victim.displayClientMessage(Component.translatable("ripperdoc.netrun.trace_" + result.name().toLowerCase())
                    .withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ---- HUD ----

    /**
     * Tells the hacker how the upload is going, and the victim that something is coming in.
     * ICE also tells the victim who is behind it.
     */
    private static void sendStatus(ServerPlayer hacker, LivingEntity target, Quickhack hack, float progress) {
        ModNetwork.sendIfListening(hacker, new NetrunNetwork.Status(NetrunNetwork.Status.OUTGOING, hack.id(),
                target.getDisplayName().getString(), progress));
        if (target instanceof ServerPlayer victim) {
            String who = Ice.tier(victim) > Ice.NONE ? hacker.getDisplayName().getString() : "";
            ModNetwork.sendIfListening(victim, new NetrunNetwork.Status(NetrunNetwork.Status.INCOMING, hack.id(), who, progress));
        }
    }

    private static void clearStatus(ServerPlayer hacker, LivingEntity target) {
        ModNetwork.sendIfListening(hacker, NetrunNetwork.Status.CLEAR);
        if (target instanceof ServerPlayer victim) ModNetwork.sendIfListening(victim, NetrunNetwork.Status.CLEAR);
    }

    /** Ends the hacker's breach as if time ran out. */
    public static void expireBreach(ServerPlayer hacker) {
        Breach breach = BREACHES.remove(hacker.getUUID());
        if (breach != null) failBreach(breach);
    }

    /** True while the hacker has an upload or a breach running. */
    public static boolean isBusy(ServerPlayer hacker) {
        return UPLOADS.containsKey(hacker.getUUID()) || BREACHES.containsKey(hacker.getUUID());
    }
}
