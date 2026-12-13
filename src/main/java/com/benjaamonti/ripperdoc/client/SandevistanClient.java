package com.benjaamonti.ripperdoc.client;

import com.benjaamonti.ripperdoc.Ripperdoc;
import com.benjaamonti.ripperdoc.RipperdocClientConfig;
import com.benjaamonti.ripperdoc.implant.Sandevistan;
import com.benjaamonti.ripperdoc.network.ModNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
//? if <26.3 {
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
//?}
import net.minecraft.client.renderer.RenderType;
//? if <26.3 {
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
//?}
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
//? if <26.3 {
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
//?}
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;
//? if >=26.3 {
/*import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.LightCoordsUtil;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
*///?}

/**
 * The client half of the Sandevistan. The server already slows mobs; here the client skips the
 * same ticks for what it moves on its own (arrows, items and the like) and stretches their drawing
 * across the skipped ticks so they glide instead of stutter. It also tints the user's screen and
 * draws the afterimages users leave behind.
 */
@EventBusSubscriber(modid = Ripperdoc.MOD_ID, value = Dist.CLIENT)
public final class SandevistanClient {
    private SandevistanClient() {}

    /** How often a user leaves an afterimage, in ticks. */
    private static final int TRAIL_SPACING = 2;
    /** Below this frame rate no afterimages are drawn. */
    private static final int MIN_FPS = 20;
    /** Every this many frames a second above the minimum allows one more afterimage. */
    private static final int FPS_PER_TRAIL = 8;
    /** Vanilla's plain white texture, for the flat glow of the afterimages. */
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    //? if >=26.3 {
    /*private record Snapshot(double x, double y, double z, float bodyYaw, float headYaw, float pitch,
                            float walkPos, float walkSpeed, float attack, LivingEntity.SwingDescription swing, int born) {}
    *///?} else {
    private record Snapshot(double x, double y, double z, float bodyYaw, float headYaw, float pitch,
                            float walkPos, float walkSpeed, float attack, int born) {}
    //?}

    private static final class Field {
        final float radius;
        final int slowdown;
        final int totalTicks;
        int ticksLeft;
        final Deque<Snapshot> trail = new ArrayDeque<>();

        Field(float radius, int slowdown, int ticks) {
            this.radius = radius;
            this.slowdown = slowdown;
            this.totalTicks = Math.max(1, ticks);
            this.ticksLeft = ticks;
        }
    }

    /** Where a slowed entity started its last real tick, so it can be drawn sliding from there. */
    private static final class Slowed {
        double x, y, z;
        float yRot, xRot;
        int sinceReal;
        int slowdown;
    }

    private static final Int2ObjectMap<Field> FIELDS = new Int2ObjectOpenHashMap<>();
    private static final Int2ObjectMap<Slowed> SLOWED = new Int2ObjectOpenHashMap<>();
    private static int clientTicks;
    /** Ticks left on the flash that marks the local player's field starting or ending. */
    private static int flash;

    public static void receive(ModNetwork.SandevistanField payload) {
        Minecraft mc = Minecraft.getInstance();
        boolean mine = mc.player != null && mc.player.getId() == payload.owner();
        if (payload.active()) {
            FIELDS.put(payload.owner(), new Field(payload.radius(), payload.slowdown(), payload.ticksLeft()));
        } else {
            FIELDS.remove(payload.owner());
            if (FIELDS.isEmpty()) SLOWED.clear();
        }
        if (mine) flash = 6;
    }

    /** True while this player's Sandevistan runs, as far as this client knows. */
    public static boolean isRunning(Player player) {
        return FIELDS.containsKey(player.getId());
    }

    @Nullable
    private static Field slowing(Entity entity) {
        if (FIELDS.isEmpty() || entity instanceof Player) return null;
        for (Int2ObjectMap.Entry<Field> entry : FIELDS.int2ObjectEntrySet()) {
            Entity owner = entity.level().getEntity(entry.getIntKey());
            if (!(owner instanceof Player) || Sandevistan.exempt(entity, owner)) continue;
            double r = entry.getValue().radius;
            if (entity.distanceToSqr(owner) <= r * r) return entry.getValue();
        }
        return null;
    }

    /**
     * Living things follow the server's slowed positions, but the client moves projectiles, items
     * and the like itself, so it skips the same ticks the server does.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntityTick(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (!entity.level().isClientSide() || entity instanceof LivingEntity || FIELDS.isEmpty()) return;
        Field field = slowing(entity);
        if (field == null) {
            SLOWED.remove(entity.getId());
            return;
        }
        Slowed slowed = SLOWED.get(entity.getId());
        boolean skip = Sandevistan.skips(entity.level().getGameTime(), entity.getId(), field.slowdown);
        if (skip) {
            event.setCanceled(true);
            if (slowed == null) {
                slowed = remember(entity, field);
            } else {
                // The tick already moved its old position up to where it is; put it back.
                entity.xOld = entity.xo = slowed.x;
                entity.yOld = entity.yo = slowed.y;
                entity.zOld = entity.zo = slowed.z;
                entity.yRotO = slowed.yRot;
                entity.xRotO = slowed.xRot;
                slowed.sinceReal = Math.min(slowed.sinceReal + 1, field.slowdown - 1);
            }
        } else {
            remember(entity, field);
        }
    }

    private static Slowed remember(Entity entity, Field field) {
        Slowed slowed = SLOWED.computeIfAbsent(entity.getId(), id -> new Slowed());
        slowed.x = entity.xOld;
        slowed.y = entity.yOld;
        slowed.z = entity.zOld;
        slowed.yRot = entity.yRotO;
        slowed.xRot = entity.xRotO;
        slowed.sinceReal = 0;
        slowed.slowdown = field.slowdown;
        return slowed;
    }

    /** The partial tick to draw an entity with, spread over the ticks it skips. Used by a mixin. */
    public static float partialTick(Entity entity, float partialTick) {
        if (SLOWED.isEmpty()) return partialTick;
        Slowed slowed = SLOWED.get(entity.getId());
        if (slowed == null) return partialTick;
        return Mth.clamp((slowed.sinceReal + partialTick) / slowed.slowdown, 0f, 1f);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        clientTicks++;
        if (flash > 0) flash--;
        if (FIELDS.isEmpty()) return;
        int trails = maxTrails(mc);
        for (Iterator<Int2ObjectMap.Entry<Field>> it = FIELDS.int2ObjectEntrySet().iterator(); it.hasNext(); ) {
            Int2ObjectMap.Entry<Field> entry = it.next();
            Field field = entry.getValue();
            // The server says when it ends; this only cleans up if that message never comes.
            if (--field.ticksLeft < -40) {
                it.remove();
                continue;
            }
            field.trail.removeIf(s -> clientTicks - s.born > trails * TRAIL_SPACING);
            if (trails == 0 || clientTicks % TRAIL_SPACING != 0) continue;
            if (mc.level.getEntity(entry.getIntKey()) instanceof Player player && !player.isInvisible()) {
                Snapshot last = field.trail.peekLast();
                if (last != null && player.distanceToSqr(last.x, last.y, last.z) < 0.04) continue;
                field.trail.addLast(new Snapshot(player.getX(), player.getY(), player.getZ(), player.yBodyRot,
                        player.yHeadRot, player.getXRot(), player.walkAnimation.position(), player.walkAnimation.speed(),
                        //? if >=26.3 {
                        /*player.getSwingAnimation(0f), player.getCurrentSwing(), clientTicks));
                        *///?} else {
                        player.getAttackAnim(0f), clientTicks));
                        //?}
                while (field.trail.size() > trails) field.trail.removeFirst();
            }
        }
        if (FIELDS.isEmpty()) SLOWED.clear();
    }

    /** Afterimages allowed right now: fewer as the frame rate drops, none below 20 frames a second. */
    static int maxTrails(Minecraft mc) {
        return trailsFor(mc.getFps(), RipperdocClientConfig.trails());
    }

    public static int trailsFor(int fps, int configured) {
        return Mth.clamp((fps - MIN_FPS) / FPS_PER_TRAIL, 0, configured);
    }

    //? if >=26.3 {
    /*@SubscribeEvent
    public static void onSubmit(SubmitCustomGeometryEvent event) {
        if (FIELDS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float now = clientTicks + partialTick;
        int life = Math.max(1, maxTrails(mc) * TRAIL_SPACING);
        for (Int2ObjectMap.Entry<Field> entry : FIELDS.int2ObjectEntrySet()) {
            if (!(mc.level.getEntity(entry.getIntKey()) instanceof AbstractClientPlayer player)) continue;
            if (player == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof AvatarRenderer<?> renderer)) continue;
            PlayerModel model = renderer.getModel();
            // A faint copy of the skin for detail, under a flat glow that cycles through colors.
            RenderType skin = RenderTypes.entityTranslucent(player.getSkin().body().texturePath());
            RenderType glow = RenderTypes.entityTranslucent(WHITE);
            Vec3 here = player.getPosition(partialTick);
            int index = 0;
            for (Snapshot snap : entry.getValue().trail) {
                float age = (now - snap.born) / life;
                index++;
                // An afterimage right on top of the user only blurs them.
                if (age >= 1f || here.distanceToSqr(snap.x, snap.y, snap.z) < 0.36) continue;
                float fade = 1f - age;
                float hue = ((now * 0.012f) + index * 0.09f) % 1f;
                int rgb = Color.HSBtoRGB(hue, 0.8f, 1f) & 0xFFFFFF;
                draw(pose, collector, skin, model, player, snap, camera, ((int) (0.3f * fade * 255) << 24) | rgb);
                draw(pose, collector, glow, model, player, snap, camera, ((int) (0.4f * fade * 255) << 24) | rgb);
            }
        }
    }

    // The model is posed from the state when the frame is drawn, so each afterimage gets its own state.
    private static void draw(PoseStack pose, SubmitNodeCollector collector, RenderType type, PlayerModel model,
                             AbstractClientPlayer player, Snapshot snap, Vec3 camera, int color) {
        AvatarRenderState state = new AvatarRenderState();
        state.id = -1;
        state.skin = player.getSkin();
        state.mainArm = player.getMainArm();
        state.swingAnimation = snap.attack;
        state.currentSwing = snap.swing;
        state.walkAnimationPos = snap.walkPos;
        state.walkAnimationSpeed = Math.min(snap.walkSpeed, 1f);
        state.ageInTicks = snap.born;
        state.bodyRot = snap.bodyYaw;
        state.yRot = Mth.wrapDegrees(snap.headYaw - snap.bodyYaw);
        state.xRot = snap.pitch;
        state.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        pose.pushPose();
        pose.translate(snap.x - camera.x, snap.y - camera.y, snap.z - camera.z);
        pose.rotate(Axis.YP.rotationDegrees(180f - snap.bodyYaw));
        pose.scale(-1f, -1f, 1f);
        pose.scale(0.9375f, 0.9375f, 0.9375f);
        pose.translate(0f, -1.501f, 0f);
        collector.submitModel(model, state, pose, type, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color, null, 0);
        pose.popPose();
    }
    *///?} else {
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || FIELDS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float now = clientTicks + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        int life = Math.max(1, maxTrails(mc) * TRAIL_SPACING);
        for (Int2ObjectMap.Entry<Field> entry : FIELDS.int2ObjectEntrySet()) {
            if (!(mc.level.getEntity(entry.getIntKey()) instanceof AbstractClientPlayer player)) continue;
            if (player == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            EntityRenderer<? super AbstractClientPlayer> renderer = mc.getEntityRenderDispatcher().getRenderer(player);
            if (!(renderer instanceof PlayerRenderer playerRenderer)) continue;
            PlayerModel<AbstractClientPlayer> model = playerRenderer.getModel();
            // A faint copy of the skin for detail, under a flat glow that cycles through colors.
            RenderType skin = RenderType.entityTranslucent(player.getSkin().texture());
            RenderType glow = RenderType.entityTranslucent(WHITE);
            Vec3 here = player.getPosition(event.getPartialTick().getGameTimeDeltaPartialTick(false));
            int index = 0;
            for (Snapshot snap : entry.getValue().trail) {
                float age = (now - snap.born) / life;
                index++;
                // An afterimage right on top of the user only blurs them.
                if (age >= 1f || here.distanceToSqr(snap.x, snap.y, snap.z) < 0.36) continue;
                float fade = 1f - age;
                float hue = ((now * 0.012f) + index * 0.09f) % 1f;
                int rgb = Color.HSBtoRGB(hue, 0.8f, 1f) & 0xFFFFFF;
                draw(pose, buffers, skin, model, player, snap, camera, ((int) (0.3f * fade * 255) << 24) | rgb);
                draw(pose, buffers, glow, model, player, snap, camera, ((int) (0.4f * fade * 255) << 24) | rgb);
            }
            buffers.endBatch(skin);
            buffers.endBatch(glow);
        }
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, RenderType type, PlayerModel<AbstractClientPlayer> model,
                             AbstractClientPlayer player, Snapshot snap, Vec3 camera, int color) {
        pose.pushPose();
        pose.translate(snap.x - camera.x, snap.y - camera.y, snap.z - camera.z);
        pose.mulPose(Axis.YP.rotationDegrees(180f - snap.bodyYaw));
        pose.scale(-1f, -1f, 1f);
        pose.scale(0.9375f, 0.9375f, 0.9375f);
        pose.translate(0f, -1.501f, 0f);
        model.attackTime = snap.attack;
        model.riding = false;
        model.young = false;
        float walkSpeed = Math.min(snap.walkSpeed, 1f);
        model.prepareMobModel(player, snap.walkPos, walkSpeed, 0f);
        model.setupAnim(player, snap.walkPos, walkSpeed, snap.born, Mth.wrapDegrees(snap.headYaw - snap.bodyYaw), snap.pitch);
        model.renderToBuffer(pose, buffers.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        pose.popPose();
    }
    //?}

    /** Tints the edges of the user's screen and shows how long the field has left. */
    public static void renderScreen(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        Field field = FIELDS.get(mc.player.getId());
        if (field == null && flash == 0) return;
        if (!RipperdocClientConfig.screenEffect()) return;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        float time = clientTicks + delta.getGameTimeDeltaPartialTick(false);
        if (field != null) {
            int rgb = Color.HSBtoRGB(0.38f + 0.06f * Mth.sin(time * 0.15f), 0.85f, 1f) & 0xFFFFFF;
            int band = Math.max(12, Math.min(width, height) / 6);
            int steps = 16;
            for (int i = 0; i < steps; i++) {
                int alpha = (int) (110 * (1f - i / (float) steps) * (1f - i / (float) steps));
                int c = (alpha << 24) | rgb;
                int inset = band * i / steps;
                int next = band * (i + 1) / steps;
                graphics.fill(inset, inset, next, height - inset, c);
                graphics.fill(width - next, inset, width - inset, height - inset, c);
                graphics.fill(next, inset, width - next, next, c);
                graphics.fill(next, height - next, width - next, height - inset, c);
            }
            // A faint scan line drifting down the screen.
            int scan = (int) ((time * 3) % (height + 20)) - 10;
            graphics.fill(0, scan, width, scan + 1, (40 << 24) | rgb);
            // Time left.
            float left = Math.max(0, field.ticksLeft) / (float) field.totalTicks;
            int barWidth = 82;
            int x = (width - barWidth) / 2;
            graphics.fill(x - 1, 5, x + barWidth + 1, 9, 0x90000000);
            graphics.fill(x, 6, x + Math.round(barWidth * left), 8, 0xFF000000 | rgb);
        }
        if (flash > 0) {
            int alpha = (int) (70 * flash / 6f);
            graphics.fill(0, 0, width, height, (alpha << 24) | 0xB0FFE0);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        FIELDS.clear();
        SLOWED.clear();
        flash = 0;
    }
}
