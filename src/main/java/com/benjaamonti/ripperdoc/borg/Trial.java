package com.benjaamonti.ripperdoc.borg;

import com.benjaamonti.ripperdoc.RipperdocConfig;
import com.benjaamonti.ripperdoc.cyberware.CyberwareManager;
import com.benjaamonti.ripperdoc.entity.CyberZombie;
import com.benjaamonti.ripperdoc.entity.Cyberpsycho;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;

/**
 * The psychosis trial that follows the final surgery: for a few minutes the new mind fights the old
 * one, the screen glitches, and containment squads come for the patient, each wave harder than the
 * last. Surviving it completes the conversion; dying loses the core.
 */
public final class Trial {
    /** Marks every mob sent by a trial. */
    public static final String SQUAD_TAG = "ripperdoc_squad";
    private static final String OWNER_KEY = "RipperdocSquadFor";
    /** Seconds before the first wave, to get out of the chamber. */
    public static final int FIRST_WAVE_DELAY = 5;

    private Trial() {}

    public static void start(ServerPlayer player) {
        BorgState state = FinalSurgery.state(player);
        state.startTrial(RipperdocConfig.FULL_BORG_TRIAL_SECONDS.getAsInt(), RipperdocConfig.FULL_BORG_TRIAL_WAVES.getAsInt());
        player.syncData(ModAttachments.BORG);
        title(player, Component.translatable("ripperdoc.borg.trial_title").withStyle(ChatFormatting.DARK_RED),
                Component.translatable("ripperdoc.borg.trial_subtitle", state.totalSeconds() / 60));
        player.sendSystemMessage(Component.translatable("ripperdoc.borg.trial_start", state.totalSeconds(), state.totalWaves())
                .withStyle(ChatFormatting.RED));
        player.level().playSound(null, player.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.PLAYERS, 1.0f, 1.4f);
    }

    /** The second a wave goes out, counted from the start of the trial. */
    public static int waveTime(int wave, int totalSeconds, int waves) {
        return Math.max(FIRST_WAVE_DELAY, wave * totalSeconds / Math.max(1, waves));
    }

    /** One second of the trial. Called for every online player in it. */
    public static void tickSecond(ServerPlayer player) {
        BorgState state = FinalSurgery.state(player);
        if (state.stage() != BorgState.Stage.TRIAL) return;
        if (state.wavesSent() < state.totalWaves()
                && state.elapsed() >= waveTime(state.wavesSent(), state.totalSeconds(), state.totalWaves())) {
            sendWave(player, state.wavesSent() + 1, state.totalWaves());
            state.waveSent();
        }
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

    // ---- Squads ----

    /** Sends wave {@code wave} of {@code waves}. Later waves are bigger and nastier; the last brings a cyberpsycho. */
    static List<Mob> sendWave(ServerPlayer player, int wave, int waves) {
        ServerLevel level = player.serverLevel();
        // Scale to a four-wave trial, so the last wave is as hard whatever the server sets.
        int step = Math.max(1, Math.round(wave * 4f / Math.max(1, waves)));
        List<Mob> squad = new ArrayList<>();
        for (int i = 0; i < 1 + step; i++) {
            CyberZombie zombie = ModEntities.CYBERZOMBIE.get().create(level);
            if (zombie != null && step >= 3 && i % 2 == 0) zombie.makeBrute();
            add(squad, zombie);
        }
        for (int i = 0; i < step - 1; i++) add(squad, ModEntities.CYBER_SKELETON.get().create(level));
        for (int i = 0; i < (step - 1) / 2; i++) add(squad, ModEntities.EMP_CREEPER.get().create(level));
        if (wave == waves) {
            Cyberpsycho psycho = ModEntities.CYBERPSYCHO.get().create(level);
            if (psycho != null) psycho.makeLesser();
            add(squad, psycho);
        }

        List<Mob> sent = new ArrayList<>();
        for (Mob mob : squad) {
            BlockPos pos = findSpot(level, player.blockPosition(), mob.getType(), level.getRandom());
            if (pos == null) pos = player.blockPosition();
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0f);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            mob.setPersistenceRequired();
            mob.addTag(SQUAD_TAG);
            //? if >=26.3 {
            /*mob.getPersistentData().store(OWNER_KEY, net.minecraft.core.UUIDUtil.CODEC, player.getUUID());
            *///?} else {
            mob.getPersistentData().putUUID(OWNER_KEY, player.getUUID());
            //?}
            mob.setTarget(player);
            if (level.addFreshEntity(mob)) sent.add(mob);
        }
        player.displayClientMessage(Component.translatable("ripperdoc.borg.wave", wave, waves).withStyle(ChatFormatting.RED), true);
        level.playSound(null, player.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.6f, 1.2f);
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
