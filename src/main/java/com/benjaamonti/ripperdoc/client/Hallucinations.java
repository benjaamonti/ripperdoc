package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModEntities;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * What cyberpsychosis looks like from inside, drawn only on the sufferer's own screen. From level 1:
 * glitches across the screen and sounds that aren't there. From level 2: chromed figures standing
 * behind you that vanish once you look at them. The borg trial is worse every minute: glitches almost
 * without pause that shake the view and fill with static, voices from every side, several phantoms that
 * look like the squads coming for you, and from the third minute some that charge. The server never
 * sees any of it.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class Hallucinations {
    private static final List<SoundEvent> PHANTOM_SOUNDS = List.of(
            SoundEvents.ZOMBIE_AMBIENT, SoundEvents.CREEPER_PRIMED, SoundEvents.ZOMBIE_STEP,
            SoundEvents.WARDEN_HEARTBEAT, SoundEvents.SKELETON_AMBIENT, SoundEvents.AMBIENT_CAVE.value());
    private static final int FIRST_PHANTOM_ID = -0x52495050;
    private static final int PHANTOM_LIFETIME = 300;
    private static final double LOOKED_AT = 0.96;

    /** Shown by the trial's phantoms, which look like the squads that are really coming. */
    private static final List<java.util.function.Supplier<? extends EntityType<?>>> TRIAL_FIGURES = List.of(
            ModEntities.CYBERZOMBIE, ModEntities.CYBERZOMBIE, ModEntities.CYBER_SKELETON, ModEntities.EMP_CREEPER,
            ModEntities.MANTIS_VINDICATOR, ModEntities.CHROMED_WITHER_SKELETON, ModEntities.BIOHACKER_WITCH,
            ModEntities.ELITE_PIGLIN_BRUTE, ModEntities.CHROMED_WARDEN);
    /** How fast a phantom that rushes the player closes in, in blocks a tick. */
    private static final double RUSH_SPEED = 0.32;

    private static int glitchTicks;
    private static long glitchSeed;
    /** How violent the current glitch is: 1 for ordinary psychosis, up to the trial's phase. */
    private static int glitchStrength = 1;
    private static final List<Phantom> phantoms = new ArrayList<>();
    private static int nextPhantomId = FIRST_PHANTOM_ID;

    /** A figure only the sufferer sees. One that rushes keeps coming even when looked at. */
    private static final class Phantom {
        final Entity figure;
        final boolean rushing;
        int age;

        Phantom(Entity figure, boolean rushing) {
            this.figure = figure;
            this.rushing = rushing;
        }
    }

    private Hallucinations() {}

    /** True while the screen is glitching, so the HUD can scramble what it shows. */
    public static boolean glitching() {
        return glitchTicks > 0;
    }

    /** The trial's phase, 1 to 5, or 0 when the player isn't in the borg trial. */
    private static int trialPhase(LocalPlayer player) {
        com.benjaamonti.ripperdoc.borg.BorgState state = player.getData(ModAttachments.BORG);
        if (state.stage() != com.benjaamonti.ripperdoc.borg.BorgState.Stage.TRIAL) return 0;
        return com.benjaamonti.ripperdoc.borg.Trial.phase(state.elapsed(), state.totalSeconds());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) return;
        if (glitchTicks > 0) glitchTicks--;
        tickPhantoms(mc.level, player);

        CyberwareData data = player.getData(ModAttachments.CYBERWARE);
        boolean exempt = player.isSpectator() || player.isCreative();
        int level = exempt ? 0 : data.psychosisLevel();
        // The psychosis trial of the borg conversion: worse than anything a human body reaches, and
        // worse every minute (phase 1 to 5).
        int phase = exempt ? 0 : trialPhase(player);
        if (phase > 0) level = 3;
        if (level <= 0) {
            glitchTicks = 0;
            glitchStrength = 1;
            clearPhantoms(mc.level);
            return;
        }

        RandomSource random = player.getRandom();
        int glitchEvery = phase > 0 ? Math.max(8, 50 - 8 * phase) : 900 / level;
        if (glitchTicks == 0 && random.nextInt(glitchEvery) == 0) {
            glitchTicks = 4 + random.nextInt(9) + 2 * phase;
            glitchSeed = random.nextLong();
            glitchStrength = Math.max(1, phase);
        }
        int soundEvery = phase > 0 ? Math.max(30, 200 - 30 * phase) : 1200 / level;
        if (random.nextInt(soundEvery) == 0) {
            playPhantomSound(mc.level, player, random);
        }
        int maxPhantoms = phase > 0 ? Math.min(phase, 4) : 1;
        int phantomEvery = phase > 0 ? Math.max(80, 400 - 60 * phase) : level >= 3 ? 900 : 1800;
        if (level >= 2 && phantoms.size() < maxPhantoms && random.nextInt(phantomEvery) == 0) {
            summonPhantom(mc.level, player, random, phase);
        }
    }

    /** During the trial's worst glitches the view lurches. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (glitchTicks <= 0 || glitchStrength < 2) return;
        Random random = new Random(glitchSeed + glitchTicks);
        float shake = glitchStrength * 1.5f;
        event.setRoll(event.getRoll() + (random.nextFloat() - 0.5f) * 2f * shake);
        event.setYaw(event.getYaw() + (random.nextFloat() - 0.5f) * shake);
        event.setPitch(event.getPitch() + (random.nextFloat() - 0.5f) * shake * 0.5f);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        phantoms.clear();
        glitchTicks = 0;
    }

    private static void playPhantomSound(ClientLevel level, LocalPlayer player, RandomSource random) {
        Vec3 at = behind(player, random, 3 + random.nextInt(6));
        SoundEvent sound = PHANTOM_SOUNDS.get(random.nextInt(PHANTOM_SOUNDS.size()));
        level.playLocalSound(at.x, player.getY(), at.z, sound, SoundSource.HOSTILE, 0.8f,
                0.8f + random.nextFloat() * 0.3f, false);
    }

    /** A point a few blocks behind the player, a little to either side. */
    private static Vec3 behind(LocalPlayer player, RandomSource random, double distance) {
        float yaw = player.getYRot() + 180f + (random.nextFloat() - 0.5f) * 120f;
        double x = -Mth.sin(yaw * Mth.DEG_TO_RAD) * distance;
        double z = Mth.cos(yaw * Mth.DEG_TO_RAD) * distance;
        return player.position().add(x, 0, z);
    }

    private static void summonPhantom(ClientLevel level, LocalPlayer player, RandomSource random, int phase) {
        // In the trial they come from any side, closer, and from the third minute some charge.
        Vec3 spot = phase > 0 ? around(player, random, 6 + random.nextInt(9)) : behind(player, random, 8 + random.nextInt(7));
        BlockPos ground = findStandingSpot(level, BlockPos.containing(spot));
        if (ground == null) return;
        EntityType<?> type = phase > 0 ? TRIAL_FIGURES.get(random.nextInt(TRIAL_FIGURES.size())).get() : ModEntities.CYBERZOMBIE.get();
        //? if >=26.3 {
        /*Entity figure = type.create(level, net.minecraft.world.entity.MobSpawnType.LOAD);
        *///?} else {
        Entity figure = type.create(level);
        //?}
        if (figure == null) return;
        figure.setId(nextPhantomId--);
        if (nextPhantomId < FIRST_PHANTOM_ID - 1_000_000) nextPhantomId = FIRST_PHANTOM_ID;
        figure.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0f, 0f);
        figure.setSilent(true);
        face(figure, player);
        level.addEntity(figure);
        phantoms.add(new Phantom(figure, phase >= 3 && random.nextInt(5) < 2));
    }

    /** A point some blocks from the player in any direction. */
    private static Vec3 around(LocalPlayer player, RandomSource random, double distance) {
        float yaw = random.nextFloat() * 360f;
        return player.position().add(-Mth.sin(yaw * Mth.DEG_TO_RAD) * distance, 0, Mth.cos(yaw * Mth.DEG_TO_RAD) * distance);
    }

    private static BlockPos findStandingSpot(ClientLevel level, BlockPos around) {
        for (int dy = 3; dy >= -4; dy--) {
            BlockPos feet = around.above(dy);
            if (level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                    && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
                return feet;
            }
        }
        return null;
    }

    private static void tickPhantoms(ClientLevel level, LocalPlayer player) {
        for (Iterator<Phantom> it = phantoms.iterator(); it.hasNext(); ) {
            Phantom phantom = it.next();
            Entity figure = phantom.figure;
            if (figure.level() != level || figure.isRemoved()) {
                it.remove();
                continue;
            }
            phantom.age++;
            face(figure, player);
            if (phantom.rushing && phantom.age > 10) rush(figure, player);
            double distance = figure.distanceTo(player);
            Vec3 toEyes = figure.getEyePosition().subtract(player.getEyePosition()).normalize();
            boolean seen = player.getViewVector(1f).dot(toEyes) > LOOKED_AT && player.hasLineOfSight(figure);
            boolean gone = phantom.rushing
                    ? distance < 1.5 || phantom.age > PHANTOM_LIFETIME
                    : (seen && phantom.age > 10) || distance < 3 || phantom.age > PHANTOM_LIFETIME;
            if (gone || distance > 48) {
                it.remove();
                vanish(level, figure, seen || phantom.rushing, phantom.rushing && distance < 1.5);
            }
        }
    }

    /** Moves a charging phantom straight at the player, over whatever is in the way. */
    private static void rush(Entity figure, LocalPlayer player) {
        Vec3 d = player.position().subtract(figure.position());
        double flat = Math.sqrt(d.x * d.x + d.z * d.z);
        if (flat < 1e-3) return;
        double step = Math.min(RUSH_SPEED, flat);
        double x = figure.getX() + d.x / flat * step;
        double z = figure.getZ() + d.z / flat * step;
        double y = figure.getY() + Mth.clamp(d.y, -0.3, 0.3);
        // The level already moved the old position up this tick, so this step is drawn smoothly.
        figure.setPos(x, y, z);
        if (figure.tickCount % 5 == 0 || player.getRandom().nextInt(5) == 0) {
            figure.level().playLocalSound(x, y, z, SoundEvents.ZOMBIE_STEP, SoundSource.HOSTILE, 0.6f, 0.7f, false);
        }
    }

    private static void clearPhantoms(ClientLevel level) {
        for (Phantom phantom : phantoms) {
            if (phantom.figure.level() == level) level.removeEntity(phantom.figure.getId(), Entity.RemovalReason.DISCARDED);
        }
        phantoms.clear();
    }

    private static void face(Entity figure, LocalPlayer player) {
        Vec3 d = player.position().subtract(figure.position());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        figure.setYRot(yaw);
        figure.setYHeadRot(yaw);
        if (figure instanceof Mob mob) mob.yBodyRot = yaw;
    }

    private static void vanish(ClientLevel level, Entity figure, boolean withFlourish, boolean inYourFace) {
        if (withFlourish) {
            RandomSource random = level.getRandom();
            for (int i = 0; i < 12; i++) {
                level.addParticle(ParticleTypes.LARGE_SMOKE, figure.getRandomX(0.6), figure.getRandomY(), figure.getRandomZ(0.6),
                        0, 0.02, 0);
            }
            level.playLocalSound(figure.getX(), figure.getY(), figure.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE,
                    1.0f, 0.6f + random.nextFloat() * 0.2f, false);
            if (inYourFace) {
                level.playLocalSound(figure.getX(), figure.getY(), figure.getZ(), SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE,
                        1.0f, 0.5f, false);
            }
            glitchTicks = Math.max(glitchTicks, inYourFace ? 14 : 6);
            glitchSeed = random.nextLong();
            if (inYourFace) glitchStrength = Math.max(glitchStrength, 4);
        }
        level.removeEntity(figure.getId(), Entity.RemovalReason.DISCARDED);
    }

    /** Torn colored bars across the screen while a glitch lasts; in the trial, static and blackouts too. */
    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (glitchTicks <= 0 || Minecraft.getInstance().options.hideGui) return;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int strength = Math.max(1, glitchStrength);
        // A new pattern every other tick, so it flickers rather than crawls.
        Random random = new Random(glitchSeed + glitchTicks / 2);
        if (strength >= 4 && random.nextInt(6) == 0) {
            // The signal drops out altogether for a moment.
            graphics.fill(0, 0, width, height, 0xE0000000);
        }
        graphics.fill(0, 0, width, height, (0x18 + 0x0C * (strength - 1)) << 24 | 0xFF0020);
        int bars = 3 + random.nextInt(5) + 3 * (strength - 1);
        int maxShift = 20 + 10 * (strength - 1);
        for (int i = 0; i < bars; i++) {
            int y = random.nextInt(height);
            int h = 1 + random.nextInt(6 + 2 * strength);
            int shift = random.nextInt(2 * maxShift + 1) - maxShift;
            int color = random.nextBoolean() ? 0x70FF2050 : 0x7020E0FF;
            graphics.fill(Math.max(0, shift), y, Math.min(width, width + shift), y + h, color);
        }
        if (strength >= 3) {
            // Static: scattered blocks of noise.
            int specks = 40 * (strength - 2);
            for (int i = 0; i < specks; i++) {
                int x = random.nextInt(width);
                int y = random.nextInt(height);
                int size = 1 + random.nextInt(3);
                int grey = 0x60 + random.nextInt(0x9F);
                graphics.fill(x, y, x + size, y + size, 0x90000000 | grey << 16 | grey << 8 | grey);
            }
        }
    }
}
