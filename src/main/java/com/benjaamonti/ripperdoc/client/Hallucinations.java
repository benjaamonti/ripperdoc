package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.cyberware.CyberwareData;
import com.benjaamonti.ripperdoc.registry.ModAttachments;
import com.benjaamonti.ripperdoc.registry.ModEntities;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * What cyberpsychosis looks like from inside, drawn only on the sufferer's own screen. From level 1:
 * glitches across the screen and sounds that aren't there. From level 2: chromed figures standing
 * behind you that vanish once you look at them. The server never sees any of it.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class Hallucinations {
    private static final List<SoundEvent> PHANTOM_SOUNDS = List.of(
            SoundEvents.ZOMBIE_AMBIENT, SoundEvents.CREEPER_PRIMED, SoundEvents.ZOMBIE_STEP,
            SoundEvents.WARDEN_HEARTBEAT, SoundEvents.SKELETON_AMBIENT, SoundEvents.AMBIENT_CAVE.value());
    private static final int FIRST_PHANTOM_ID = -0x52495050;
    private static final int PHANTOM_LIFETIME = 300;
    private static final double LOOKED_AT = 0.96;

    private static int glitchTicks;
    private static long glitchSeed;
    private static Entity phantom;
    private static int phantomAge;
    private static int nextPhantomId = FIRST_PHANTOM_ID;

    private Hallucinations() {}

    /** True while the screen is glitching, so the HUD can scramble what it shows. */
    public static boolean glitching() {
        return glitchTicks > 0;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.isPaused()) return;
        if (glitchTicks > 0) glitchTicks--;
        if (phantom != null) tickPhantom(mc.level, player);

        CyberwareData data = player.getData(ModAttachments.CYBERWARE);
        int level = player.isSpectator() || player.isCreative() ? 0 : data.psychosisLevel();
        // The psychosis trial of the borg conversion: the worst it gets, and the glitches come thick.
        boolean trial = player.getData(ModAttachments.BORG).stage() == com.benjaamonti.ripperdoc.borg.BorgState.Stage.TRIAL;
        if (trial) level = 3;
        if (level <= 0) {
            glitchTicks = 0;
            if (phantom != null) vanish(mc.level, false);
            return;
        }

        RandomSource random = player.getRandom();
        if (glitchTicks == 0 && random.nextInt(trial ? 60 : 900 / level) == 0) {
            glitchTicks = 4 + random.nextInt(9);
            glitchSeed = random.nextLong();
        }
        if (random.nextInt(1200 / level) == 0) {
            playPhantomSound(mc.level, player, random);
        }
        if (level >= 2 && phantom == null && random.nextInt(level >= 3 ? 900 : 1800) == 0) {
            summonPhantom(mc.level, player, random);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        phantom = null;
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

    private static void summonPhantom(ClientLevel level, LocalPlayer player, RandomSource random) {
        Vec3 spot = behind(player, random, 8 + random.nextInt(7));
        BlockPos ground = findStandingSpot(level, BlockPos.containing(spot));
        if (ground == null) return;
        //? if >=26.3 {
        /*Entity figure = ModEntities.CYBERZOMBIE.get().create(level, net.minecraft.world.entity.MobSpawnType.LOAD);
        *///?} else {
        Entity figure = ModEntities.CYBERZOMBIE.get().create(level);
        //?}
        if (figure == null) return;
        figure.setId(nextPhantomId--);
        if (nextPhantomId < FIRST_PHANTOM_ID - 1_000_000) nextPhantomId = FIRST_PHANTOM_ID;
        figure.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0f, 0f);
        figure.setSilent(true);
        face(figure, player);
        level.addEntity(figure);
        phantom = figure;
        phantomAge = 0;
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

    private static void tickPhantom(ClientLevel level, LocalPlayer player) {
        if (phantom.level() != level || phantom.isRemoved()) {
            phantom = null;
            return;
        }
        phantomAge++;
        face(phantom, player);
        double distance = phantom.distanceTo(player);
        Vec3 toEyes = phantom.getEyePosition().subtract(player.getEyePosition()).normalize();
        boolean seen = player.getViewVector(1f).dot(toEyes) > LOOKED_AT && player.hasLineOfSight(phantom);
        if ((seen && phantomAge > 10) || distance < 3 || distance > 48 || phantomAge > PHANTOM_LIFETIME) {
            vanish(level, seen);
        }
    }

    private static void face(Entity figure, LocalPlayer player) {
        Vec3 d = player.position().subtract(figure.position());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        figure.setYRot(yaw);
        figure.setYHeadRot(yaw);
        if (figure instanceof Mob mob) mob.yBodyRot = yaw;
    }

    private static void vanish(ClientLevel level, boolean withFlourish) {
        Entity figure = phantom;
        phantom = null;
        if (withFlourish) {
            RandomSource random = level.getRandom();
            for (int i = 0; i < 12; i++) {
                level.addParticle(ParticleTypes.LARGE_SMOKE, figure.getRandomX(0.6), figure.getRandomY(), figure.getRandomZ(0.6),
                        0, 0.02, 0);
            }
            level.playLocalSound(figure.getX(), figure.getY(), figure.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE,
                    1.0f, 0.6f + random.nextFloat() * 0.2f, false);
            glitchTicks = Math.max(glitchTicks, 6);
            glitchSeed = random.nextLong();
        }
        level.removeEntity(figure.getId(), Entity.RemovalReason.DISCARDED);
    }

    /** Torn colored bars across the screen while a glitch lasts. */
    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (glitchTicks <= 0 || Minecraft.getInstance().options.hideGui) return;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        // A new pattern every other tick, so it flickers rather than crawls.
        Random random = new Random(glitchSeed + glitchTicks / 2);
        graphics.fill(0, 0, width, height, 0x18FF0020);
        int bars = 3 + random.nextInt(5);
        for (int i = 0; i < bars; i++) {
            int y = random.nextInt(height);
            int h = 1 + random.nextInt(6);
            int shift = random.nextInt(41) - 20;
            int color = random.nextBoolean() ? 0x70FF2050 : 0x7020E0FF;
            graphics.fill(Math.max(0, shift), y, Math.min(width, width + shift), y + h, color);
        }
    }
}
