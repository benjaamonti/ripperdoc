package com.benjaamonti.ripperdoc.borg;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.cyberware.Psychosis;
import com.benjaamonti.ripperdoc.entity.ChromedWarden;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import com.benjaamonti.ripperdoc.entity.EliteBrute;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModDamageTypes;
import com.benjaamonti.ripperdoc.registry.ModEffects;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;

/**
 * The psychosis trial that follows the final surgery: for a few minutes the new mind fights the old
 * one. The sky turns red, the patient's head gets worse every minute, and squads of chromed mobs keep
 * coming without pause, more of them and nastier as the clock runs down, with a chromed warden rising
 * near the end.
 * Surviving it completes the conversion; dying loses the core.
 */
public final class Trial {
    /** Marks every mob sent by a trial. */
    public static final String SQUAD_TAG = "ripperdoc_squad";
    private static final String OWNER_KEY = "RipperdocSquadFor";
    /** Seconds before the first squad members arrive, to get out of the chamber. */
    public static final int FIRST_SPAWN_DELAY = 5;
    /** The trial gets worse in this many steps, one a minute in a five-minute trial. */
    public static final int PHASES = 5;
    /** Squad members further than this from the patient, or in another world, are called back. */
    public static final double LEASH = 48.0;

    private Trial() {}

    public static void start(ServerPlayer player) {
        BorgState state = FinalSurgery.state(player);
        state.startTrial(RipperdocConfig.FULL_BORG_TRIAL_SECONDS.getAsInt(), FIRST_SPAWN_DELAY);
        player.syncData(ModAttachments.BORG);
        title(player, Component.translatable("ripperdoc.borg.trial_title").withStyle(ChatFormatting.DARK_RED),
                Component.translatable("ripperdoc.borg.trial_subtitle", state.totalSeconds() / 60));
        player.sendSystemMessage(Component.translatable("ripperdoc.borg.trial_start", state.totalSeconds())
                .withStyle(ChatFormatting.RED));
        player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 1.0f, 1.4f);
    }

    /** How bad things are, from 1 to {@link #PHASES}, this far into the trial. */
    public static int phase(int elapsed, int totalSeconds) {
        return Mth.clamp(1 + elapsed * PHASES / Math.max(1, totalSeconds), 1, PHASES);
    }

    /** Squad members that can be after the patient at once in a phase, growing to {@code max} in the last one. */
    public static int squadLimit(int phase, int max) {
        if (max <= 0) return 0;
        return Math.max(1, Math.round(max * (2f + phase) / (2f + PHASES)));
    }

    /** Seconds between arrivals in a phase. */
    public static int spawnInterval(int phase) {
        return phase >= 4 ? 2 : phase >= 2 ? 3 : 4;
    }

    /** Squad members that arrive together in a phase, when there's room for them. */
    public static int spawnCount(int phase) {
        return phase >= 5 ? 3 : phase >= 3 ? 2 : 1;
    }

    /** The second the {@code index}-th chromed warden (from 0) rises: the first at 70% of the trial, the rest by 90%. */
    public static int wardenTime(int index, int count, int totalSeconds) {
        return totalSeconds * (7 * count + 2 * index) / (10 * Math.max(1, count));
    }

    /** One second of the trial. Called for every online player in it. */
    public static void tickSecond(ServerPlayer player) {
        BorgState state = FinalSurgery.state(player);
        if (state.stage() != BorgState.Stage.TRIAL) return;
        int elapsed = state.elapsed();
        int phase = phase(elapsed, state.totalSeconds());
        if (elapsed > 0 && phase > phase(elapsed - 1, state.totalSeconds())) worsen(player, phase);

        int near = rally(player);
        if (elapsed >= state.nextSpawn()) {
            int room = squadLimit(phase, RipperdocConfig.FULL_BORG_TRIAL_SQUAD.getAsInt()) - near;
            int sent = room > 0 ? send(player, Math.min(room, spawnCount(phase)), phase).size() : 0;
            state.squadSent(sent, elapsed + spawnInterval(phase));
        }
        int wardens = RipperdocConfig.FULL_BORG_TRIAL_WARDENS.getAsInt();
        if (state.wardensSent() < wardens && elapsed >= wardenTime(state.wardensSent(), wardens, state.totalSeconds())) {
            sendWarden(player);
            state.wardenSent();
        }
        psychosis(player, phase, elapsed);

        state.countDown();
        if (state.secondsLeft() <= 0) {
            complete(player);
        } else {
            player.syncData(ModAttachments.BORG);
        }
    }

    /** The patient made it: they're a full borg now, for good. */
    public static void complete(ServerPlayer player) {
        FinalSurgery.state(player).reset();
        player.syncData(ModAttachments.BORG);
        CyberwareManager.ensureInitialized(player).setBorg(true);
        CyberwareManager.refresh(player);
        dismissSquad(player);
        player.removeAllEffects();
        title(player, Component.translatable("ripperdoc.borg.done_title").withStyle(ChatFormatting.AQUA),
                Component.translatable("ripperdoc.borg.done_subtitle"));
        player.sendSystemMessage(Component.translatable("ripperdoc.borg.done").withStyle(ChatFormatting.AQUA));
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    /** The patient died before the end: the core is spent and they stay as they were. */
    public static void lose(ServerPlayer player) {
        FinalSurgery.state(player).reset();
        player.syncData(ModAttachments.BORG);
        dismissSquad(player);
        player.sendSystemMessage(Component.translatable("ripperdoc.borg.trial_failed").withStyle(ChatFormatting.RED));
    }

    private static void worsen(ServerPlayer player, int phase) {
        player.displayClientMessage(Component.translatable("ripperdoc.borg.worse", phase, PHASES).withStyle(ChatFormatting.DARK_RED), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.7f, 0.9f + phase * 0.05f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0f, 0.8f);
    }

    // ---- The psychosis ----

    /**
     * The trial's cyberpsychosis, worse than any a human body reaches and worse each minute. Neuropozyne
     * doesn't hold it back: the fight is inside the new mind. Respects the server's psychosis mode.
     */
    public static void psychosis(ServerPlayer player, int phase, int elapsed) {
        if (Psychosis.mode() != RipperdocConfig.PsychosisMode.FULL || CyberwareManager.isProtected(player)) return;
        RandomSource random = player.getRandom();
        effect(player, ModEffects.REJECTION, 0);
        effect(player, MobEffects.HUNGER, 0);
        effect(player, MobEffects.WEAKNESS, phase >= 3 ? 1 : 0);
        if (phase >= 2) effect(player, MobEffects.MOVEMENT_SLOWDOWN, phase >= 4 ? 1 : 0);
        if (phase >= 3) effect(player, MobEffects.DIG_SLOWDOWN, 0);

        if (random.nextFloat() < 0.04f * phase && !player.hasEffect(MobEffects.CONFUSION)) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, true, true));
        }
        if (random.nextFloat() < 0.03f * phase && !player.hasEffect(MobEffects.DARKNESS)) {
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, true, true));
        }
        if (phase >= 4 && random.nextFloat() < 0.04f) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, true, true));
        }
        if (elapsed % rejectionInterval(phase) == 0) {
            player.hurt(ModDamageTypes.rejection(player.level()), (float) RipperdocConfig.REJECTION_DAMAGE.getAsDouble());
        }
    }

    /** Seconds between hits of rejection damage in a phase. */
    public static int rejectionInterval(int phase) {
        return phase >= 5 ? 3 : phase >= 3 ? 4 : 5;
    }

    private static void effect(ServerPlayer player, Holder<MobEffect> effect, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, true));
    }

    // ---- Squads ----

    /**
     * Keeps this player's squad on them: members too far away or in another world are called back, and
     * the rest are set on the player again. Returns how many are still after them, not counting wardens.
     */
    static int rally(ServerPlayer player) {
        int near = 0;
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            List<Mob> squad = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof Mob mob && mob.isAlive() && isSquadOf(mob, player.getUUID())) squad.add(mob);
            }
            for (Mob mob : squad) {
                if (level != player.level() || mob.distanceToSqr(player) > LEASH * LEASH) {
                    mob.discard();
                    continue;
                }
                if (!(mob instanceof Warden)) near++;
                aim(mob, player);
            }
        }
        return near;
    }

    /** Sends {@code count} squad members picked for the phase. */
    static List<Mob> send(ServerPlayer player, int count, int phase) {
        ServerLevel level = player.serverLevel();
        List<Mob> squad = new ArrayList<>();
        for (int i = 0; i < count; i++) add(squad, pick(level, phase, level.getRandom()));
        return place(player, squad, phase, MobSpawnType.EVENT);
    }

    /**
     * The chromed mobs a squad is drawn from, with their weight in each phase: chromed zombies early on,
     * then every modified enemy there is, the worst of them in the last minutes.
     */
    public enum Kind {
        ZOMBIE(6, 4, 3, 2, 1),
        HUSK(2, 2, 2, 2, 1),
        ZOMBIE_BRUTE(0, 1, 2, 2, 2),
        SKELETON(2, 2, 2, 2, 2),
        ZOMBIFIED_PIGLIN(1, 1, 1, 1, 1),
        EMP_CREEPER(0, 1, 2, 2, 2),
        POLAR_BEAR(0, 1, 1, 1, 1),
        WITCH(0, 1, 1, 2, 2),
        WITHER_SKELETON(0, 0, 1, 2, 2),
        MANTIS_VINDICATOR(0, 0, 1, 2, 3),
        NETRUNNER_EVOKER(0, 0, 1, 1, 2),
        DRONE_VEX(0, 0, 1, 1, 2),
        ZOGLIN(0, 0, 0, 1, 2),
        ELITE_BRUTE(0, 0, 0, 1, 2);

        final int[] weights;

        Kind(int... weights) {
            this.weights = weights;
        }

        /** How often this kind is picked in a phase, against the others. */
        public int weight(int phase) {
            return weights[Mth.clamp(phase, 1, PHASES) - 1];
        }

        @Nullable
        public Mob create(ServerLevel level) {
            return switch (this) {
                case ZOMBIE -> ModEntities.CYBERZOMBIE.get().create(level);
                case HUSK -> ModEntities.CYBER_HUSK.get().create(level);
                case ZOMBIE_BRUTE -> {
                    CyberZombie brute = ModEntities.CYBERZOMBIE.get().create(level);
                    if (brute != null) brute.makeBrute();
                    yield brute;
                }
                case SKELETON -> ModEntities.CYBER_SKELETON.get().create(level);
                case ZOMBIFIED_PIGLIN -> ModEntities.CHROMED_ZOMBIFIED_PIGLIN.get().create(level);
                case EMP_CREEPER -> ModEntities.EMP_CREEPER.get().create(level);
                case POLAR_BEAR -> ModEntities.CHROMED_POLAR_BEAR.get().create(level);
                case WITCH -> ModEntities.BIOHACKER_WITCH.get().create(level);
                case WITHER_SKELETON -> ModEntities.CHROMED_WITHER_SKELETON.get().create(level);
                case MANTIS_VINDICATOR -> ModEntities.MANTIS_VINDICATOR.get().create(level);
                case NETRUNNER_EVOKER -> ModEntities.NETRUNNER_EVOKER.get().create(level);
                case DRONE_VEX -> ModEntities.DRONE_VEX.get().create(level);
                case ZOGLIN -> ModEntities.CHROMED_ZOGLIN.get().create(level);
                case ELITE_BRUTE -> {
                    EliteBrute brute = ModEntities.ELITE_PIGLIN_BRUTE.get().create(level);
                    // Out of the Nether a brute would turn into a zombified piglin halfway through the trial.
                    if (brute != null) brute.setImmuneToZombification(true);
                    yield brute;
                }
            };
        }
    }

    /** One squad member picked by the phase's weights. */
    static Kind pickKind(int phase, RandomSource random) {
        int index = Mth.clamp(phase, 1, PHASES) - 1;
        int total = 0;
        for (Kind kind : Kind.values()) total += kind.weights[index];
        int roll = random.nextInt(total);
        for (Kind kind : Kind.values()) {
            roll -= kind.weights[index];
            if (roll < 0) return kind;
        }
        return Kind.ZOMBIE;
    }

    @Nullable
    static Mob pick(ServerLevel level, int phase, RandomSource random) {
        return pickKind(phase, random).create(level);
    }

    /** The chromed warden: it rises out of the ground near the patient, already after them. */
    public static List<Mob> sendWarden(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        ChromedWarden warden = ModEntities.CHROMED_WARDEN.get().create(level);
        if (warden == null) return List.of();
        player.displayClientMessage(Component.translatable("ripperdoc.borg.warden_coming").withStyle(ChatFormatting.DARK_RED), true);
        return place(player, List.of(warden), 0, MobSpawnType.TRIGGERED);
    }

    /**
     * Sets a squad member on the player. Mobs that think with a brain (brutes, zoglins) need it in their
     * memory, and a warden needs to be angry at them; the rest just take the target.
     */
    public static void aim(Mob mob, ServerPlayer player) {
        if (mob instanceof Warden warden) {
            warden.increaseAngerAt(player, 150, false);
            return;
        }
        mob.getBrain().setMemory(MemoryModuleType.ANGRY_AT, player.getUUID());
        mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, player);
        if (mob.getTarget() != player) mob.setTarget(player);
    }

    /** Puts the squad members around the player, set on them, tougher in later phases. */
    private static List<Mob> place(ServerPlayer player, List<Mob> squad, int phase, MobSpawnType spawnType) {
        ServerLevel level = player.serverLevel();
        List<Mob> sent = new ArrayList<>();
        for (Mob mob : squad) {
            BlockPos pos = findSpot(level, player.blockPosition(), mob.getType(), level.getRandom());
            if (pos == null) pos = player.blockPosition();
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0f);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), spawnType, null);
            mob.setPersistenceRequired();
            mob.addTag(SQUAD_TAG);
            //? if >=26.3 {
            /*mob.getPersistentData().store(OWNER_KEY, net.minecraft.core.UUIDUtil.CODEC, player.getUUID());
            *///?} else {
            mob.getPersistentData().putUUID(OWNER_KEY, player.getUUID());
            //?}
            AttributeInstance follow = mob.getAttribute(Attributes.FOLLOW_RANGE);
            if (follow != null && follow.getBaseValue() < LEASH) follow.setBaseValue(LEASH);
            if (phase >= 3) mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            if (phase >= 5) mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, MobEffectInstance.INFINITE_DURATION, 0, false, false));
            aim(mob, player);
            if (level.addFreshEntity(mob)) sent.add(mob);
        }
        return sent;
    }

    private static void add(List<Mob> squad, @Nullable Mob mob) {
        if (mob != null) squad.add(mob);
    }

    /** Open ground 8 to 16 blocks from the player, within 8 blocks up or down. */
    @Nullable
    static BlockPos findSpot(ServerLevel level, BlockPos near, EntityType<?> type, RandomSource random) {
        for (int i = 0; i < 24; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            int r = 8 + random.nextInt(9);
            int x = near.getX() + (int) Math.round(Math.cos(angle) * r);
            int z = near.getZ() + (int) Math.round(Math.sin(angle) * r);
            for (int dy = 8; dy >= -8; dy--) {
                BlockPos pos = new BlockPos(x, near.getY() + dy, z);
                if (!level.isLoaded(pos)) break;
                if (!SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, type)) continue;
                if (!level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) continue;
                return pos;
            }
        }
        return null;
    }

    public static boolean isSquadOf(Entity entity, UUID player) {
        //? if >=26.3 {
        /*return entity.getTags().contains(SQUAD_TAG)
                && entity.getPersistentData().read(OWNER_KEY, net.minecraft.core.UUIDUtil.CODEC).filter(player::equals).isPresent();
        *///?} else {
        return entity.getTags().contains(SQUAD_TAG) && entity.getPersistentData().hasUUID(OWNER_KEY)
                && entity.getPersistentData().getUUID(OWNER_KEY).equals(player);
        //?}
    }

    /** Sends home whatever is left of this player's squads, in every loaded world. */
    public static void dismissSquad(ServerPlayer player) {
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            List<Entity> squad = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (isSquadOf(entity, player.getUUID())) squad.add(entity);
            }
            squad.forEach(Entity::discard);
        }
    }

    private static void title(ServerPlayer player, Component title, Component subtitle) {
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        player.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
